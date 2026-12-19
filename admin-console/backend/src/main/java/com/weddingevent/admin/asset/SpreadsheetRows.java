package com.weddingevent.admin.asset;

import com.weddingevent.common.exception.AppException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.dhatim.fastexcel.reader.Cell;
import org.dhatim.fastexcel.reader.CellType;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.dhatim.fastexcel.reader.Sheet;

/** Reads the rows of an uploaded .csv or .xlsx file as text cells (CR-19). Knows nothing about wardrobe items. */
final class SpreadsheetRows {

    /** One record; {@code line} is its line (CSV) or row (Excel) number in the file, the header being 1 */
    record Line(int line, List<String> cells) {
        String cell(int i) {
            return i < cells.size() ? cells.get(i).trim() : "";
        }

        boolean isBlank() {
            return cells.stream().allMatch(String::isBlank);
        }
    }

    /** One sheet (a CSV is one sheet named null); {@code rows} counts its data rows up to limit + 1; {@code lines} is empty when not read */
    record Table(String name, boolean matches, int rows, boolean selected, List<Line> lines) {}

    private static final List<String> TEMPLATE_HEADER = List.of("ma", "ten", "loai");

    private SpreadsheetRows() {}

    /**
     * The sheets of the file. Read: the ones in {@code wanted}, or when it is null every sheet whose header starts like the
     * template (Mã, Tên, Loại), or the first sheet when none does. Each sheet keeps at most {@code limit + 1} data rows, so a
     * caller can tell the file is too long without holding it all (a small .xlsx can unzip to millions of rows).
     * A file that can't be read, or a wanted sheet it doesn't have, is a 400.
     */
    static List<Table> read(String fileName, byte[] file, List<String> wanted, int limit) {
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            List<Line> all = csv(new String(file, StandardCharsets.UTF_8));
            List<String> header = all.isEmpty() || all.getFirst().line() != 1 ? List.of() : all.getFirst().cells();
            List<Line> data = all.stream().filter(l -> l.line() > 1 && !l.isBlank()).limit(limit + 1L).toList();
            return List.of(new Table(null, matches(header), data.size(), true, data));
        }
        if (name.endsWith(".xlsx")) {
            return xlsx(file, wanted, limit);
        }
        throw AppException.badRequest("BAD_REQUEST", "Chỉ nhận file .csv hoặc .xlsx");
    }

    private static List<Table> xlsx(byte[] file, List<String> wanted, int limit) {
        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(file))) {
            List<Sheet> sheets = workbook.getSheets().toList();
            List<String> names = sheets.stream().map(Sheet::getName).toList();
            if (wanted != null) {
                wanted.stream().filter(w -> !names.contains(w)).findFirst().ifPresent(w -> {
                    throw AppException.badRequest("BAD_REQUEST", "File không có sheet \"" + w + "\"");
                });
            }
            List<Table> tables = new ArrayList<>();
            for (int i = 0; i < sheets.size(); i++) {
                tables.add(sheet(sheets.get(i), wanted, i == 0, limit));
            }
            boolean anyMatch = tables.stream().anyMatch(Table::matches);
            return tables.stream().map(t -> {
                boolean selected = wanted != null ? wanted.contains(t.name()) : anyMatch ? t.matches() : t == tables.getFirst();
                return new Table(t.name(), t.matches(), t.rows(), selected, selected ? t.lines() : List.of());
            }).toList();
        } catch (AppException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw AppException.badRequest("BAD_REQUEST", "Không đọc được file Excel, hãy lưu lại dạng .xlsx");
        }
    }

    /** Counts the data rows; keeps them only when the sheet may be read (wanted, like the template, or the first as fallback) */
    private static Table sheet(Sheet sheet, List<String> wanted, boolean first, int limit) throws IOException {
        List<String> header = List.of();
        List<Line> lines = new ArrayList<>();
        int count = 0;
        try (Stream<Row> rows = sheet.openStream()) {
            Iterator<Row> it = rows.iterator();
            while (it.hasNext()) {
                Row r = it.next();
                Line line = line(r);
                if (r.getRowNum() == 1) {
                    header = line.cells();
                    continue;
                }
                if (line.isBlank()) {
                    continue;
                }
                if (++count > limit) {
                    break;
                }
                boolean keep = wanted != null ? wanted.contains(sheet.getName()) : matches(header) || first;
                if (keep) {
                    lines.add(line);
                }
            }
        }
        return new Table(sheet.getName(), matches(header), count, false, lines);
    }

    private static Line line(Row r) {
        List<String> cells = new ArrayList<>();
        for (int i = 0; i < r.getCellCount(); i++) {
            cells.add(r.getOptionalCell(i).map(SpreadsheetRows::text).orElse(""));
        }
        return new Line(r.getRowNum(), cells);
    }

    /** "Mã", "MA", "ma" all match: case and Vietnamese marks are ignored */
    static boolean matches(List<String> header) {
        if (header.size() < TEMPLATE_HEADER.size()) {
            return false;
        }
        for (int i = 0; i < TEMPLATE_HEADER.size(); i++) {
            String plain = Normalizer.normalize(header.get(i).trim().toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "");
            if (!plain.equals(TEMPLATE_HEADER.get(i))) {
                return false;
            }
        }
        return true;
    }

    /** Excel keeps 3 as the number 3.0; the import wants "3" */
    private static String text(Cell cell) {
        if (cell.getType() == CellType.NUMBER) {
            BigDecimal n = cell.asNumber();
            return n.stripTrailingZeros().toPlainString();
        }
        return cell.getText() == null ? "" : cell.getText();
    }

    /** Every record, the header (line 1) included. RFC 4180 with the delimiter guessed from the header (Excel in Vietnamese saves ';'); quoted cells may hold delimiters and line breaks */
    static List<Line> csv(String text) {
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        int headerEnd = text.indexOf('\n') < 0 ? text.length() : text.indexOf('\n');
        String header = text.substring(0, headerEnd);
        char delimiter = header.chars().filter(c -> c == ';').count() > header.chars().filter(c -> c == ',').count() ? ';' : ',';

        List<Line> lines = new ArrayList<>();
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        int line = 1, start = 1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    if (c == '\n') {
                        line++;
                    }
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == delimiter) {
                cells.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                cells.add(cell.toString());
                cell.setLength(0);
                lines.add(new Line(start, List.copyOf(cells)));
                cells.clear();
                start = ++line;
            } else {
                cell.append(c);
            }
        }
        cells.add(cell.toString());
        lines.add(new Line(start, List.copyOf(cells)));
        return lines;
    }
}
