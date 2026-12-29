package com.weddingevent.admin.asset;

import com.weddingevent.common.domain.Asset;
import com.weddingevent.common.domain.AssetReservation;
import com.weddingevent.common.domain.enums.AssetCategory;
import com.weddingevent.common.domain.enums.AssetStatus;
import com.weddingevent.common.domain.enums.ReservationStatus;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.AssetRepository;
import com.weddingevent.common.repository.AssetReservationRepository;
import com.weddingevent.common.util.VndFormatter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Wardrobe & equipment with the maintenance-buffer lock (FN-ADM-ASSET-01/02/03). */
@Service
public class AssetService {

    /** {@code outOfService}: marked broken by hand (CR-27), unlike MAINTENANCE from the cleaning days */
    public record AssetDto(
            String id, String code, String name, AssetCategory category, String size,
            AssetStatus status, boolean outOfService, LocalDate nextBookingDate, int maintenanceBufferDays) {}

    public record AssetConflictDto(String assetCode, String assetName, LocalDate date, String message) {}

    /** FN-ADM-ASSET-03; {@code busyUntil} is null when the item is out of service */
    public record AvailabilityDto(String id, String code, String name, String size, boolean available, LocalDate busyUntil, String conflictReason) {}

    /** CR-36: each studio names its items its own way; only the column's 20 characters limit the code */
    public static final int CODE_MAX = 20;

    public record CreateAssetRequest(
            @NotBlank @Size(max = CODE_MAX, message = "Mã tối đa 20 ký tự") String code,
            @NotBlank @Size(max = 200) String name,
            @NotNull AssetCategory category,
            @Size(max = 20) String size,
            @Min(0) @Max(30) int maintenanceBufferDays) {
        /** Cut before the 20-character check, so spaces around a valid code don't reject it */
        public CreateAssetRequest {
            code = code == null ? null : code.trim();
        }
    }

    public record AssetStatusRequest(@NotNull AssetStatus status) {}

    private final AssetRepository assets;
    private final AssetReservationRepository reservations;
    private final Clock clock;

    public AssetService(AssetRepository assets, AssetReservationRepository reservations, Clock clock) {
        this.assets = assets;
        this.reservations = reservations;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AssetDto> list(AssetCategory category) {
        LocalDate today = LocalDate.now(clock);
        List<Asset> items = category == null ? assets.findAllByOrderByCodeAsc() : assets.findByCategoryOrderByCodeAsc(category);
        Map<UUID, List<AssetReservation>> byAsset = active(items, today);
        return items.stream().map(a -> toDto(a, byAsset.getOrDefault(a.getId(), List.of()), today)).toList();
    }

    /** Reservations still holding these items on {@code day} or later, by item */
    public Map<UUID, List<AssetReservation>> active(List<Asset> items, LocalDate day) {
        return reservations.findActive(items.stream().map(Asset::getId).toList(), day).stream()
                .collect(Collectors.groupingBy(r -> r.getAsset().getId()));
    }

    /**
     * Status on {@code day} derived from rentals: rented or handed over and not back -> IN_USE, cleaning days -> MAINTENANCE,
     * otherwise the manually set status.
     */
    public static AssetStatus effectiveStatus(Asset asset, List<AssetReservation> active, LocalDate day) {
        for (AssetReservation r : active) {
            if (day.isBefore(r.getStartDate())) {
                continue;
            }
            boolean back = r.getStatus() == ReservationStatus.RETURNED && !day.isBefore(r.getEndDate());
            if (!back && (r.getStatus() == ReservationStatus.PICKED_UP || !day.isAfter(r.getEndDate()))) {
                return AssetStatus.IN_USE;
            }
            if (r.getLockEndDate().isAfter(r.getEndDate()) && !day.isAfter(r.getLockEndDate())) {
                return AssetStatus.MAINTENANCE;
            }
        }
        return asset.getStatus();
    }

    /** Last day the reservation keeps the item: an item still out counts as coming back today (FN-ADM-ASSET-04) */
    public static LocalDate lockedUntil(AssetReservation r, LocalDate today) {
        if (r.getStatus() != ReservationStatus.PICKED_UP) {
            return r.getLockEndDate();
        }
        LocalDate stillOut = today.plusDays(r.getAsset().getMaintenanceBufferDays());
        return stillOut.isAfter(r.getLockEndDate()) ? stillOut : r.getLockEndDate();
    }

    /** FN-ADM-ASSET-01: the reservation keeping the item busy longest within [start, end + buffer], if any */
    public static Optional<AssetReservation> blocking(Asset asset, LocalDate start, LocalDate end, List<AssetReservation> active, LocalDate today) {
        LocalDate lockEnd = end.plusDays(asset.getMaintenanceBufferDays());
        return active.stream()
                .filter(r -> r.getAsset().getId().equals(asset.getId()))
                .filter(r -> !r.getStartDate().isAfter(lockEnd) && !lockedUntil(r, today).isBefore(start))
                .max(Comparator.comparing(r -> lockedUntil(r, today)));
    }

    /** Pairs of reservations of the same item whose lock windows overlap (e.g. imported or legacy data, a late return) */
    @Transactional(readOnly = true)
    public List<AssetConflictDto> conflicts() {
        LocalDate today = LocalDate.now(clock);
        List<AssetConflictDto> result = new ArrayList<>();
        active(assets.findAllByOrderByCodeAsc(), today).forEach((assetId, list) -> {
            for (int i = 1; i < list.size(); i++) {
                AssetReservation prev = list.get(i - 1);
                AssetReservation next = list.get(i);
                LocalDate prevUntil = lockedUntil(prev, today);
                if (!next.getStartDate().isAfter(prevUntil)) {
                    Asset a = next.getAsset();
                    result.add(new AssetConflictDto(a.getCode(), a.getName(), next.getStartDate(),
                            "Sản phẩm \"" + a.getCode() + " (" + a.getName() + ")\" đang được xếp cho 2 lịch thuê chồng lấn: "
                                    + VndFormatter.date(prev.getStartDate()) + " và " + VndFormatter.date(next.getStartDate())
                                    + " (bảo dưỡng đến " + VndFormatter.date(prevUntil) + "). Vui lòng kiểm tra lại lịch."));
                }
            }
        });
        return result;
    }

    /** FN-ADM-ASSET-03: which items of a category (and size) are free for these dates; writes nothing */
    @Transactional(readOnly = true)
    public List<AvailabilityDto> availability(AssetCategory category, String size, LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw AppException.badRequest("BAD_REQUEST", "Ngày trả phải sau hoặc bằng ngày nhận");
        }
        LocalDate today = LocalDate.now(clock);
        List<Asset> items = assets.findByCategoryOrderByCodeAsc(category).stream()
                .filter(a -> size == null || size.isBlank() || size.trim().equalsIgnoreCase(a.getSize()))
                .toList();
        Map<UUID, List<AssetReservation>> byAsset = active(items, start);
        return items.stream().map(a -> {
            if (a.getStatus() == AssetStatus.MAINTENANCE) {
                return new AvailabilityDto(a.getId().toString(), a.getCode(), a.getName(), a.getSize(), false, null, "Đang ngưng dùng để sửa chữa");
            }
            return blocking(a, start, end, byAsset.getOrDefault(a.getId(), List.of()), today)
                    .map(r -> new AvailabilityDto(a.getId().toString(), a.getCode(), a.getName(), a.getSize(), false, lockedUntil(r, today), busyReason(r, today)))
                    .orElseGet(() -> new AvailabilityDto(a.getId().toString(), a.getCode(), a.getName(), a.getSize(), true, null, null));
        }).toList();
    }

    private static String busyReason(AssetReservation r, LocalDate today) {
        String who = ReservationService.clientName(r);
        return (who == null ? "Đã giữ" : "Giữ cho " + who) + " " + VndFormatter.date(r.getStartDate()) + " – " + VndFormatter.date(r.getEndDate())
                + (r.getStatus() == ReservationStatus.PICKED_UP && r.getEndDate().isBefore(today) ? ", khách chưa trả" : "")
                + ", giặt hấp đến " + VndFormatter.date(lockedUntil(r, today));
    }

    @Transactional
    public AssetDto create(CreateAssetRequest req) {
        String code = req.code();
        if (assets.existsByCodeIgnoreCase(code)) {
            throw AppException.conflict("ASSET_CODE_EXISTS", "Mã sản phẩm " + code + " đã tồn tại");
        }
        Asset a = new Asset();
        a.setCode(code);
        a.setName(req.name().trim());
        a.setCategory(req.category());
        a.setSize(req.size() == null || req.size().isBlank() ? "N/A" : req.size().trim());
        a.setMaintenanceBufferDays(req.maintenanceBufferDays());
        return toDto(assets.save(a), List.of(), LocalDate.now(clock));
    }

    /** FN-ADM-ASSET-02 (v1.2.9): marks an item broken (MAINTENANCE) or repaired (AVAILABLE); reservations stay as they are */
    @Transactional
    public AssetDto setStatus(UUID id, AssetStatus status) {
        if (status == AssetStatus.IN_USE) {
            throw AppException.invalidField("status", "Trạng thái phải là AVAILABLE hoặc MAINTENANCE");
        }
        Asset a = assets.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("sản phẩm", id));
        a.setStatus(status);
        LocalDate today = LocalDate.now(clock);
        return toDto(a, active(List.of(a), today).getOrDefault(id, List.of()), today);
    }

    private static AssetDto toDto(Asset a, List<AssetReservation> active, LocalDate today) {
        LocalDate next = active.stream()
                .map(AssetReservation::getStartDate)
                .filter(d -> !d.isBefore(today))
                .min(Comparator.naturalOrder())
                .orElse(null);
        return new AssetDto(a.getId().toString(), a.getCode(), a.getName(), a.getCategory(), a.getSize(),
                effectiveStatus(a, active, today), a.getStatus() == AssetStatus.MAINTENANCE, next, a.getMaintenanceBufferDays());
    }
}
