package com.weddingevent.admin.asset;

import com.weddingevent.admin.notification.NotificationService;
import com.weddingevent.admin.security.CurrentStudio;
import com.weddingevent.admin.security.CurrentUser;
import com.weddingevent.common.domain.Asset;
import com.weddingevent.common.domain.AssetReservation;
import com.weddingevent.common.domain.Booking;
import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.Lead;
import com.weddingevent.common.domain.enums.AssetStatus;
import com.weddingevent.common.domain.enums.BookingStatus;
import com.weddingevent.common.domain.enums.ContractStatus;
import com.weddingevent.common.domain.enums.Permission;
import com.weddingevent.common.domain.enums.ReservationStatus;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.AssetRepository;
import com.weddingevent.common.repository.AssetReservationRepository;
import com.weddingevent.common.repository.BookingRepository;
import com.weddingevent.common.repository.ContractRepository;
import com.weddingevent.common.repository.LeadRepository;
import com.weddingevent.common.repository.UserRepository;
import com.weddingevent.common.util.VndFormatter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reservations of items: who for, approval, pickup and return (FN-ADM-ASSET-01/03/04, CR-27). */
@Service
public class ReservationService {

    /** Reservations a cancelled booking or contract gives back: the item hasn't left yet */
    public static final Set<ReservationStatus> NOT_PICKED_UP = EnumSet.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED);

    public record ReservationDto(
            String id, String assetId, String assetCode, String assetName, String bookingId, String contractId, String contractNumber,
            String clientName, LocalDate startDate, LocalDate endDate, LocalDate lockEndDate, ReservationStatus status,
            String createdById, Instant pickedUpAt, String pickedUpByName, String returnNote) {

        static ReservationDto of(AssetReservation r) {
            Contract c = contractOf(r);
            return new ReservationDto(r.getId().toString(), r.getAsset().getId().toString(), r.getAsset().getCode(), r.getAsset().getName(),
                    r.getBooking() == null ? null : r.getBooking().getId().toString(),
                    c == null ? null : c.getId().toString(), c == null ? null : c.getContractNumber(), ReservationService.clientName(r),
                    r.getStartDate(), r.getEndDate(), r.getLockEndDate(), r.getStatus(),
                    r.getCreatedById() == null ? null : r.getCreatedById().toString(), r.getPickedUpAt(),
                    r.getPickedUpBy() == null ? null : r.getPickedUpBy().getFullName(), r.getReturnNote());
        }
    }

    /** {@code assetId} accepts either the UUID or the asset code (spec example uses "VAY-001"); at most one link */
    public record ReserveRequest(
            @NotBlank String assetId,
            @NotNull LocalDate rentalStartDate,
            @NotNull LocalDate rentalEndDate,
            UUID bookingId,
            UUID contractId,
            UUID leadId) {}

    public record CancelRequest(@Size(max = 200) String reason) {}

    public enum ReturnCondition { OK, NEEDS_REPAIR }

    public record ReturnRequest(@NotNull LocalDate returnDate, @NotNull ReturnCondition condition, @Size(max = 200) String note) {}

    public record HandoverDto(List<ReservationDto> pending, List<ReservationDto> toPickup, List<ReservationDto> toReturn, List<ReservationDto> overdueReturns) {}

    private final AssetRepository assets;
    private final AssetReservationRepository reservations;
    private final BookingRepository bookings;
    private static final EnumSet<ContractStatus> RUNNING_CONTRACT =
            EnumSet.of(ContractStatus.DRAFT, ContractStatus.DEPOSITED, ContractStatus.IN_PROGRESS);

    private final ContractRepository contracts;
    private final LeadRepository leads;
    private final UserRepository users;
    private final NotificationService notifications;
    private final Clock clock;

    public ReservationService(AssetRepository assets, AssetReservationRepository reservations,
            BookingRepository bookings, ContractRepository contracts, LeadRepository leads, UserRepository users,
            NotificationService notifications, Clock clock) {
        this.assets = assets;
        this.reservations = reservations;
        this.bookings = bookings;
        this.contracts = contracts;
        this.leads = leads;
        this.users = users;
        this.notifications = notifications;
        this.clock = clock;
    }

    static Contract contractOf(AssetReservation r) {
        return r.getContract() != null ? r.getContract() : r.getBooking() == null ? null : r.getBooking().getContract();
    }

    /** The customer of the booking, contract or lead; null when it is linked to none */
    static String clientName(AssetReservation r) {
        if (r.getBooking() != null) {
            return r.getBooking().getCustomerName();
        }
        if (r.getContract() != null) {
            return r.getContract().getCustomerName();
        }
        return r.getLead() == null ? null : r.getLead().getName();
    }

    /**
     * FN-ADM-ASSET-01: lock range = [rentalStart, rentalEnd + buffer]; 409 ASSET_NOT_AVAILABLE on overlap or when the item
     * is out of service. The asset row is locked so concurrent rentals are serialized. Without ASSET_APPROVE it waits as PENDING.
     */
    @Transactional
    public ReservationDto reserve(ReserveRequest req, CurrentUser user) {
        if (req.rentalEndDate().isBefore(req.rentalStartDate())) {
            throw AppException.badRequest("BAD_REQUEST", "Ngày trả phải sau hoặc bằng ngày nhận");
        }
        if (Stream.of(req.bookingId(), req.contractId(), req.leadId()).filter(java.util.Objects::nonNull).count() > 1) {
            throw AppException.badRequest("BAD_REQUEST", "Chỉ gắn với một lịch hẹn, một hợp đồng hoặc một khách");
        }
        Asset asset = assets.findByIdForUpdate(resolveAssetId(req.assetId()))
                .orElseThrow(() -> new ResourceNotFoundException("sản phẩm", req.assetId()));
        if (asset.getStatus() == AssetStatus.MAINTENANCE) {
            throw AppException.conflict("ASSET_NOT_AVAILABLE", "Trang phục " + asset.getCode() + " đang ngưng dùng để sửa chữa.");
        }
        LocalDate today = LocalDate.now(clock);
        AssetService.blocking(asset, req.rentalStartDate(), req.rentalEndDate(), reservations.findActive(List.of(asset.getId()), req.rentalStartDate()), today)
                .ifPresent(r -> {
                    throw AppException.conflict("ASSET_NOT_AVAILABLE",
                            "Trang phục " + asset.getCode() + " đang vướng lịch bảo dưỡng giặt hấp đến ngày "
                                    + VndFormatter.date(AssetService.lockedUntil(r, today)) + ", vui lòng chọn ngày khác hoặc trang phục khác.");
                });

        AssetReservation r = new AssetReservation();
        if (req.bookingId() != null) {
            Booking b = bookings.findById(req.bookingId()).orElseThrow(() -> new ResourceNotFoundException("lịch hẹn", req.bookingId()));
            if (b.getStatus() == BookingStatus.CANCELLED) {
                throw AppException.conflict("INVALID_STATUS_TRANSITION", "Lịch hẹn đã hủy, không giữ đồ được");
            }
            r.setBooking(b);
        }
        if (req.contractId() != null) {
            Contract c = contracts.findById(req.contractId()).orElseThrow(() -> new ResourceNotFoundException("hợp đồng", req.contractId()));
            if (c.getStatus() == ContractStatus.CANCELLED) {
                throw AppException.conflict("CONTRACT_LOCKED", "Hợp đồng " + c.getContractNumber() + " đã hủy, không giữ đồ được");
            }
            r.setContract(c);
        }
        if (req.leadId() != null) {
            Lead lead = leads.findById(req.leadId()).orElseThrow(() -> new ResourceNotFoundException("khách hàng", req.leadId()));
            // CR-30: a customer with a running contract gets the item on that contract, so the contract shows it
            Contract running = contracts.findFirstByLeadIdAndStatusInOrderByCreatedAtDesc(lead.getId(), RUNNING_CONTRACT).orElse(null);
            if (running != null) {
                r.setContract(running);
            } else {
                r.setLead(lead);
            }
        }
        r.setAsset(asset);
        r.setStartDate(req.rentalStartDate());
        r.setEndDate(req.rentalEndDate());
        r.setLockEndDate(req.rentalEndDate().plusDays(asset.getMaintenanceBufferDays()));
        r.setCreatedById(user.id());
        boolean approved = CurrentUser.can(Permission.ASSET_APPROVE);
        r.setStatus(approved ? ReservationStatus.CONFIRMED : ReservationStatus.PENDING);
        r = reservations.save(r);
        if (!approved) {
            notifications.notifyUsers(users.findIdsAllowedTo(Permission.ASSET_APPROVE, CurrentStudio.require()).stream(), user.id(),
                    "Giữ đồ chờ duyệt ⏳", summary(r));
        }
        return ReservationDto.of(r);
    }

    @Transactional
    public ReservationDto approve(UUID id, CurrentUser user) {
        AssetReservation r = lock(id);
        if (r.getStatus() != ReservationStatus.PENDING) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION", "Chỉ duyệt được giữ lịch đang chờ duyệt");
        }
        r.setStatus(ReservationStatus.CONFIRMED);
        notifyCreator(r, user, "Giữ đồ đã duyệt ✅", summary(r));
        return ReservationDto.of(r);
    }

    /** Rejecting a pending one is cancelling it; without ASSET_APPROVE only one's own */
    @Transactional
    public ReservationDto cancel(UUID id, String reason, CurrentUser user) {
        AssetReservation r = lock(id);
        if (!CurrentUser.can(Permission.ASSET_APPROVE) && !user.id().equals(r.getCreatedById())) {
            throw AppException.forbidden("FORBIDDEN", "Bạn chỉ hủy được giữ lịch do mình tạo");
        }
        if (!NOT_PICKED_UP.contains(r.getStatus())) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION", "Chỉ hủy được giữ lịch chưa giao đồ");
        }
        r.setStatus(ReservationStatus.CANCELLED);
        String why = reason == null || reason.isBlank() ? "" : " Lý do: " + reason.trim();
        notifyCreator(r, user, "Giữ đồ bị hủy ❌", summary(r) + why);
        return ReservationDto.of(r);
    }

    /** FN-ADM-ASSET-04: the customer takes the item */
    @Transactional
    public ReservationDto pickup(UUID id, CurrentUser user) {
        AssetReservation r = lock(id);
        if (r.getStatus() != ReservationStatus.CONFIRMED) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION",
                    r.getStatus() == ReservationStatus.PENDING ? "Giữ lịch đang chờ duyệt" : "Chỉ giao được đồ đã giữ lịch, chưa giao");
        }
        LocalDate today = LocalDate.now(clock);
        if (today.isBefore(r.getStartDate())) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION", "Chưa tới ngày nhận đồ (" + VndFormatter.date(r.getStartDate()) + ")");
        }
        Asset asset = assets.findByIdForUpdate(r.getAsset().getId()).orElseThrow();
        if (asset.getStatus() == AssetStatus.MAINTENANCE) {
            throw AppException.conflict("ASSET_NOT_AVAILABLE", "Trang phục " + asset.getCode() + " đang ngưng dùng để sửa chữa.");
        }
        if (reservations.existsByAssetIdAndStatus(asset.getId(), ReservationStatus.PICKED_UP)) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION", "Khách trước chưa trả " + asset.getCode());
        }
        r.setStatus(ReservationStatus.PICKED_UP);
        r.setPickedUpAt(clock.instant());
        r.setPickedUpBy(users.getReferenceById(user.id()));
        return ReservationDto.of(r);
    }

    /**
     * FN-ADM-ASSET-04: the item is back. The cleaning days start from the real return date; a broken item goes out of service.
     * Saved even when that now runs into the next rental, which the whole studio is warned about.
     */
    @Transactional
    public ReservationDto giveBack(UUID id, ReturnRequest req) {
        AssetReservation r = lock(id);
        if (r.getStatus() != ReservationStatus.PICKED_UP) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION", "Chỉ nhận trả được đồ đã giao");
        }
        LocalDate today = LocalDate.now(clock);
        if (req.returnDate().isBefore(r.getStartDate()) || req.returnDate().isAfter(today)) {
            throw AppException.invalidField("returnDate", "Ngày trả phải từ ngày nhận đến hôm nay");
        }
        Asset asset = assets.findByIdForUpdate(r.getAsset().getId()).orElseThrow();
        boolean broken = req.condition() == ReturnCondition.NEEDS_REPAIR;
        r.setStatus(ReservationStatus.RETURNED);
        r.setEndDate(req.returnDate());
        r.setLockEndDate(req.returnDate().plusDays(asset.getMaintenanceBufferDays()));
        r.setReturnNote(req.note() == null || req.note().isBlank() ? null : req.note().trim());
        if (broken) {
            asset.setStatus(AssetStatus.MAINTENANCE);
        }
        reservations.findActive(List.of(asset.getId()), r.getStartDate()).stream()
                .filter(next -> NOT_PICKED_UP.contains(next.getStatus()) && !next.getId().equals(r.getId()))
                .filter(next -> broken || !next.getStartDate().isAfter(r.getLockEndDate()))
                .findFirst()
                .ifPresent(next -> notifications.notify("Ảnh hưởng lịch thuê kế tiếp 🚨",
                        asset.getCode() + " (" + asset.getName() + ") "
                                + (broken ? "trả về bị hỏng" : "trả ngày " + VndFormatter.date(req.returnDate()) + ", giặt hấp đến " + VndFormatter.date(r.getLockEndDate()))
                                + ", ảnh hưởng lượt của " + nameOrDash(next) + " từ " + VndFormatter.date(next.getStartDate()) + "."));
        return ReservationDto.of(r);
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> ofAsset(UUID assetId) {
        assets.findById(assetId).orElseThrow(() -> new ResourceNotFoundException("sản phẩm", assetId));
        return reservations.findByAssetIdAndStatusNotOrderByStartDateDesc(assetId, ReservationStatus.CANCELLED).stream().map(ReservationDto::of).toList();
    }

    /** Of one booking, or of one contract including its bookings' */
    @Transactional(readOnly = true)
    public List<ReservationDto> of(UUID bookingId, UUID contractId) {
        if ((bookingId == null) == (contractId == null)) {
            throw AppException.badRequest("BAD_REQUEST", "Cần đúng một trong bookingId, contractId");
        }
        List<AssetReservation> found = bookingId != null
                ? reservations.findByBookingIdAndStatusNotOrderByStartDateAsc(bookingId, ReservationStatus.CANCELLED)
                : reservations.findOfContract(contractId);
        return found.stream().map(ReservationDto::of).toList();
    }

    /** What needs doing today (FN-ADM-ASSET-04) */
    @Transactional(readOnly = true)
    public HandoverDto handover() {
        LocalDate today = LocalDate.now(clock);
        List<AssetReservation> active = reservations.findActive(assets.findAllByOrderByCodeAsc().stream().map(Asset::getId).toList(), today);
        return new HandoverDto(
                pick(active, r -> r.getStatus() == ReservationStatus.PENDING),
                pick(active, r -> r.getStatus() == ReservationStatus.CONFIRMED && !today.isBefore(r.getStartDate()) && !today.isAfter(r.getEndDate())),
                pick(active, r -> r.getStatus() == ReservationStatus.PICKED_UP && r.getEndDate().equals(today)),
                pick(active, r -> r.getStatus() == ReservationStatus.PICKED_UP && r.getEndDate().isBefore(today)));
    }

    private static List<ReservationDto> pick(List<AssetReservation> active, java.util.function.Predicate<AssetReservation> which) {
        return active.stream().filter(which).map(ReservationDto::of).toList();
    }

    /** A cancelled booking or contract gives back what was held for it and hasn't been picked up */
    @Transactional
    public void releaseBooking(UUID bookingId) {
        reservations.findByBookingIdAndStatusIn(bookingId, NOT_PICKED_UP).forEach(r -> r.setStatus(ReservationStatus.CANCELLED));
    }

    @Transactional
    public void releaseContract(UUID contractId) {
        reservations.findByContractIdAndStatusIn(contractId, NOT_PICKED_UP).forEach(r -> r.setStatus(ReservationStatus.CANCELLED));
    }

    private AssetReservation lock(UUID id) {
        return reservations.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("giữ lịch", id));
    }

    /** Only a full 36-character id is read as one: Java also parses short forms like "1-2-3-4-5", a valid code since CR-36 */
    private UUID resolveAssetId(String idOrCode) {
        if (idOrCode.length() == 36) {
            try {
                return UUID.fromString(idOrCode);
            } catch (IllegalArgumentException notUuid) {
                // a 36-character code would need more than the 20 allowed, so this is a bad id
            }
        }
        return assets.findByCodeIgnoreCase(idOrCode.trim())
                .map(Asset::getId)
                .orElseThrow(() -> new ResourceNotFoundException("sản phẩm", idOrCode));
    }

    private void notifyCreator(AssetReservation r, CurrentUser actor, String title, String description) {
        notifications.notifyUsers(Stream.ofNullable(r.getCreatedById()), actor.id(), title, description);
    }

    private static String nameOrDash(AssetReservation r) {
        String name = clientName(r);
        return name == null ? "—" : name;
    }

    private static String summary(AssetReservation r) {
        return r.getAsset().getCode() + " (" + r.getAsset().getName() + ") cho " + nameOrDash(r) + ", "
                + VndFormatter.date(r.getStartDate()) + " – " + VndFormatter.date(r.getEndDate()) + ".";
    }
}
