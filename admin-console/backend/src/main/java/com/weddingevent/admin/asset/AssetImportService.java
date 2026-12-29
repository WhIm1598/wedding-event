package com.weddingevent.admin.asset;

import com.weddingevent.common.domain.Asset;
import com.weddingevent.common.domain.enums.AssetCategory;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.repository.AssetRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Wardrobe import from a CSV or Excel file (CR-19, FN-ADM-ASSET-05): preview, then the same check again when applying */
@Service
public class AssetImportService {

    public record ImportRequest(
            @NotBlank @Size(max = 255) String fileName,
            @NotNull String content,
            /** null = false, like updateExisting: Jackson 3 refuses a missing primitive */
            Boolean apply,
            Boolean updateExisting,
            /** .xlsx: the sheets to read; null = every sheet laid out like the template */
            List<String> sheets) {}

    /** A sheet of the file: {@code rows} = its data rows (1001 means "more than 1000"); {@code selected} = read this time */
    public record SheetDto(String name, boolean matches, int rows, boolean selected) {}

    public enum RowStatus { NEW, UPDATE, SKIP, ERROR }

    public record ImportRowDto(String sheet, int row, String code, String name, AssetCategory category, String size, Integer maintenanceBufferDays,
            RowStatus status, String error) {}

    /** {@code tooManyRows}: the sheets read hold over 1000 rows, so a preview lists only the sheets (importing them is a 400) */
    public record ImportResultDto(boolean applied, int created, int updated, int skipped, int errors, boolean tooManyRows,
            List<SheetDto> sheets, List<ImportRowDto> rows) {}

    static final int MAX_ROWS = 1000;
    static final int MAX_BYTES = 2 * 1024 * 1024;

    private static final Map<String, AssetCategory> CATEGORIES = Map.of(
            "váy", AssetCategory.DRESS, "dress", AssetCategory.DRESS,
            "vest", AssetCategory.SUIT, "suit", AssetCategory.SUIT,
            "thiết bị", AssetCategory.CAMERA_EQUIPMENT, "camera_equipment", AssetCategory.CAMERA_EQUIPMENT);

    private final AssetRepository assets;

    public AssetImportService(AssetRepository assets) {
        this.assets = assets;
    }

    @Transactional
    public ImportResultDto importFile(ImportRequest req) {
        boolean apply = Boolean.TRUE.equals(req.apply()), updateExisting = Boolean.TRUE.equals(req.updateExisting());
        byte[] file;
        try {
            file = Base64.getDecoder().decode(req.content());
        } catch (IllegalArgumentException e) {
            throw AppException.badRequest("BAD_REQUEST", "Nội dung file không hợp lệ");
        }
        if (file.length > MAX_BYTES) {
            throw AppException.badRequest("BAD_REQUEST", "File tối đa 2 MB");
        }
        List<SpreadsheetRows.Table> tables = SpreadsheetRows.read(req.fileName(), file, req.sheets(), MAX_ROWS);
        List<SheetDto> sheets = tables.stream().map(t -> new SheetDto(t.name(), t.matches(), t.rows(), t.selected())).toList();
        if (tables.stream().filter(SpreadsheetRows.Table::selected).mapToInt(t -> t.lines().size()).sum() > MAX_ROWS) {
            if (apply) {
                throw AppException.badRequest("BAD_REQUEST", "Mỗi lần nhập tối đa " + MAX_ROWS + " dòng");
            }
            return new ImportResultDto(false, 0, 0, 0, 0, true, sheets, List.of());
        }

        Map<String, Asset> existing = assets.findAll().stream()
                .collect(Collectors.toMap(a -> a.getCode().toUpperCase(Locale.ROOT), Function.identity()));
        Set<String> seen = new HashSet<>();
        List<ImportRowDto> rows = new ArrayList<>();
        Map<RowStatus, Integer> counts = new HashMap<>();
        for (SpreadsheetRows.Table table : tables) {
            for (SpreadsheetRows.Line line : table.lines()) {
                ImportRowDto row = check(table.name(), line, existing, seen, updateExisting);
                rows.add(row);
                counts.merge(row.status(), 1, Integer::sum);
                if (apply) {
                    write(row, existing);
                }
            }
        }
        if (apply) {
            try {
                assets.flush();
            } catch (DataIntegrityViolationException e) {
                // someone added one of these codes after the check above
                throw AppException.conflict("ASSET_CODE_EXISTS", "Có mã vừa được thêm bởi người khác, hãy xem trước lại rồi nhập");
            }
        }
        return new ImportResultDto(apply, counts.getOrDefault(RowStatus.NEW, 0), counts.getOrDefault(RowStatus.UPDATE, 0),
                counts.getOrDefault(RowStatus.SKIP, 0), counts.getOrDefault(RowStatus.ERROR, 0), false, sheets, rows);
    }

    /** Same rules as adding one item (FN-ADM-ASSET-02) */
    private static ImportRowDto check(String sheet, SpreadsheetRows.Line line, Map<String, Asset> existing, Set<String> seen, boolean updateExisting) {
        String code = line.cell(0);
        String key = code.toUpperCase(Locale.ROOT);
        String name = line.cell(1);
        AssetCategory category = CATEGORIES.get(line.cell(2).toLowerCase(Locale.ROOT));
        String size = line.cell(3).isEmpty() ? "N/A" : line.cell(3);
        Integer buffer = parseBuffer(line.cell(4));

        String error = null;
        if (code.isEmpty() || code.length() > AssetService.CODE_MAX) {
            error = "Mã bắt buộc, tối đa 20 ký tự";
        } else if (!seen.add(key)) {
            error = "Trùng mã trong file";
        } else if (name.isEmpty() || name.length() > 200) {
            error = "Tên bắt buộc, tối đa 200 ký tự";
        } else if (category == null) {
            error = "Loại phải là Váy, Vest hoặc Thiết bị";
        } else if (size.length() > 20) {
            error = "Size tối đa 20 ký tự";
        } else if (buffer == null) {
            error = "Số ngày giặt hấp phải là số nguyên từ 0 đến 30";
        } else if (existing.containsKey(key) && existing.get(key).getCategory() != category) {
            error = "Loại khác với món đã có trong kho";
        }
        RowStatus status = error != null ? RowStatus.ERROR
                : !existing.containsKey(key) ? RowStatus.NEW
                : updateExisting ? RowStatus.UPDATE : RowStatus.SKIP;
        return new ImportRowDto(sheet, line.line(), code, name, category, size, buffer, status, error);
    }

    private static Integer parseBuffer(String text) {
        try {
            int days = Integer.parseInt(text);
            return days >= 0 && days <= 30 ? days : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void write(ImportRowDto row, Map<String, Asset> existing) {
        Asset a = switch (row.status()) {
            case NEW -> {
                Asset created = new Asset();
                created.setCode(row.code());
                created.setCategory(row.category());
                yield created;
            }
            case UPDATE -> existing.get(row.code().toUpperCase(Locale.ROOT));
            default -> null;
        };
        if (a == null) {
            return;
        }
        a.setName(row.name());
        a.setSize(row.size());
        a.setMaintenanceBufferDays(row.maintenanceBufferDays());
        assets.save(a);
    }
}
