package com.weddingevent.admin.booking;

import com.weddingevent.admin.asset.ReservationService;
import com.weddingevent.admin.notification.NotificationService;
import com.weddingevent.admin.security.CurrentStudio;
import com.weddingevent.admin.security.CurrentUser;
import com.weddingevent.admin.staff.StaffService;
import com.weddingevent.admin.support.DateRange;
import com.weddingevent.common.domain.Booking;
import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.ContractItem;
import com.weddingevent.common.domain.Lead;
import com.weddingevent.common.domain.ServicePackage;
import com.weddingevent.common.domain.StaffMember;
import com.weddingevent.common.domain.User;
import com.weddingevent.common.domain.enums.BookingStatus;
import com.weddingevent.common.domain.enums.ContractStatus;
import com.weddingevent.common.domain.enums.Permission;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.BookingRepository;
import com.weddingevent.common.repository.ContractRepository;
import com.weddingevent.common.repository.LeadRepository;
import com.weddingevent.common.repository.ServicePackageRepository;
import com.weddingevent.common.repository.StaffRepository;
import com.weddingevent.common.repository.UserRepository;
import com.weddingevent.common.util.VndFormatter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Smart booking calendar (FN-ADM-CAL-01 / 02 / 04 / 05). */
@Service
public class BookingService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    public enum CalendarView { DAY, WEEK, MONTH }

    public record StaffRefDto(String id, String name, String role) {}

    public record BookingDto(
            String id, LocalDate date, String time, String clientName, String phone, String type,
            String packageName, String venueAddress, BookingStatus status, List<StaffRefDto> assignedStaff, String contractId,
            String contractNumber, String createdById, String description) {

        static BookingDto of(Booking b) {
            List<StaffRefDto> staff = b.getStaff().stream()
                    .sorted(Comparator.comparing(StaffMember::getCode))
                    .map(s -> new StaffRefDto(s.getId().toString(), s.getFullName(), s.getPosition()))
                    .toList();
            return new BookingDto(
                    b.getId().toString(), b.getEventDate(), b.getEventTime().format(HH_MM), b.getCustomerName(), b.getPhone(),
                    b.getType(), b.getServicePackage() == null ? "—" : b.getServicePackage().getName(), b.getVenueAddress(),
                    b.getStatus(), staff, b.getContract() == null ? null : b.getContract().getId().toString(),
                    b.getContract() == null ? null : b.getContract().getContractNumber(),
                    b.getCreatedById() == null ? null : b.getCreatedById().toString(), b.getDescription());
        }
    }

    /** {@code contractId} / {@code leadId} (v1.1, FN-ADM-CRM-03): a contract's phone and package fill the blanks. */
    public record CreateBookingRequest(
            @NotBlank @Size(max = 100) String clientName,
            @Pattern(regexp = "^$|" + StaffService.VN_PHONE, message = "Số điện thoại không hợp lệ") String phone,
            UUID servicePackageId,
            @NotBlank @Size(max = 100) String type,
            @NotNull LocalDate eventDate,
            @NotNull @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Giờ hẹn phải có dạng HH:mm") String eventTime,
            @Size(max = 255) String venueAddress,
            List<UUID> staffIds,
            UUID contractId,
            UUID leadId,
            @Size(max = 1000, message = "Mô tả công việc tối đa 1000 ký tự") String description) {}

    /** FN-ADM-CAL-04; cancelling goes through its own endpoint (FN-ADM-CAL-03) */
    public record UpdateStatusRequest(@NotNull BookingStatus status) {}

    /** FN-ADM-CAL-05; the reason must fit in a notification next to the customer and type */
    public record RejectBookingRequest(@NotBlank @Size(max = 200) String reason) {}

    private static final EnumSet<BookingStatus> NOT_STARTED = EnumSet.of(BookingStatus.UPCOMING, BookingStatus.CONFIRMED);

    private final BookingRepository bookings;
    private final StaffRepository staff;
    private final ServicePackageRepository packages;
    private final ContractRepository contracts;
    private final LeadRepository leads;
    private final ReservationService reservations;
    private final UserRepository users;
    private final NotificationService notifications;
    private final Clock clock;

    public BookingService(BookingRepository bookings, StaffRepository staff, ServicePackageRepository packages,
            ContractRepository contracts, LeadRepository leads, ReservationService reservations, UserRepository users,
            NotificationService notifications, Clock clock) {
        this.bookings = bookings;
        this.staff = staff;
        this.packages = packages;
        this.contracts = contracts;
        this.leads = leads;
        this.reservations = reservations;
        this.users = users;
        this.notifications = notifications;
        this.clock = clock;
    }

    /**
     * Without BOOKING_VIEW_ALL the caller sees the bookings they are assigned to or created (CR-26), whatever staffId says.
     * Cancelled bookings are hidden unless {@code includeCancelled} is set.
     */
    @Transactional(readOnly = true)
    public List<BookingDto> calendar(CalendarView view, LocalDate date, UUID staffId, boolean includeCancelled, CurrentUser user) {
        DateRange range = switch (view) {
            case DAY -> DateRange.day(date);
            case WEEK -> DateRange.week(date);
            case MONTH -> DateRange.month(date);
        };
        List<Booking> result;
        if (!CurrentUser.can(Permission.BOOKING_VIEW_ALL)) {
            result = bookings.findVisibleToStaffBetween(user.staffMemberId(), user.id(), range.from(), range.to());
        } else if (staffId != null) {
            result = bookings.findVisibleToStaffBetween(staffId, null, range.from(), range.to());
        } else {
            result = bookings.findByEventDateBetweenOrderByEventDateAscEventTimeAsc(range.from(), range.to());
        }
        return result.stream()
                .filter(b -> includeCancelled || b.getStatus() != BookingStatus.CANCELLED)
                .map(BookingDto::of)
                .toList();
    }

    /** CR-15: every session of the contract, limited like {@link #calendar} without BOOKING_VIEW_ALL */
    @Transactional(readOnly = true)
    public List<BookingDto> ofContract(UUID contractId, CurrentUser user) {
        return visible(bookings.findByContractIdOrderByEventDateAscEventTimeAsc(contractId), user);
    }

    /** CR-25: the customer's bookings, directly or through their contracts, as the caller may see them */
    @Transactional(readOnly = true)
    public List<BookingDto> ofCustomer(UUID leadId, CurrentUser user) {
        return visible(bookings.findOfLead(leadId), user);
    }

    private static List<BookingDto> visible(List<Booking> found, CurrentUser user) {
        boolean seesAll = CurrentUser.can(Permission.BOOKING_VIEW_ALL);
        return found.stream()
                .filter(b -> seesAll || user.id().equals(b.getCreatedById()) || isAssigned(b, user))
                .map(BookingDto::of)
                .toList();
    }

    private static boolean isAssigned(Booking b, CurrentUser user) {
        return b.getStaff().stream().anyMatch(s -> s.getId().equals(user.staffMemberId()));
    }

    /** Rejects with 409 STAFF_SCHEDULE_CONFLICT when an assigned staff member is already booked at that slot. */
    @Transactional
    public BookingDto create(CreateBookingRequest req, CurrentUser user) {
        if (req.eventDate().isBefore(LocalDate.now(clock))) {
            throw AppException.badRequest("BAD_REQUEST", "Ngày hẹn không được ở trong quá khứ");
        }
        LocalTime time = LocalTime.parse(req.eventTime(), HH_MM);
        List<UUID> staffIds = req.staffIds() == null ? List.of() : List.copyOf(new HashSet<>(req.staffIds()));
        List<StaffMember> assigned = staff.findAllByIdForUpdate(staffIds);
        if (assigned.size() != staffIds.size()) {
            throw AppException.badRequest("STAFF_NOT_FOUND", "Có nhân sự không tồn tại trong danh sách phân công");
        }
        if (!staffIds.isEmpty()) {
            List<String> busy = bookings.findBusyStaffNames(req.eventDate(), time, staffIds, BookingStatus.CANCELLED);
            if (!busy.isEmpty()) {
                throw AppException.conflict("STAFF_SCHEDULE_CONFLICT",
                        "Nhân sự " + String.join(", ", busy) + " đã có lịch vào khung giờ này");
            }
        }
        Contract contract = req.contractId() == null ? null
                : contracts.findById(req.contractId()).orElseThrow(() -> new ResourceNotFoundException("hợp đồng", req.contractId()));
        Lead lead = req.leadId() == null ? null
                : leads.findById(req.leadId()).orElseThrow(() -> new ResourceNotFoundException("khách hàng", req.leadId()));
        if (contract != null) {
            if (contract.getStatus() == ContractStatus.CANCELLED) {
                throw AppException.conflict("CONTRACT_LOCKED", "Hợp đồng " + contract.getContractNumber() + " đã hủy, không đặt lịch được");
            }
            if (lead != null && contract.getLead() != null && !contract.getLead().getId().equals(lead.getId())) {
                throw AppException.invalidField("leadId", "Khách hàng không phải là khách của hợp đồng này");
            }
            if (contract.getLead() != null) {
                lead = contract.getLead();
            }
        }
        ServicePackage pkg = contract != null ? contractPackage(contract, req.servicePackageId())
                : req.servicePackageId() == null ? null
                : packages.findByIdAndStudioId(req.servicePackageId(), CurrentStudio.require()).orElseThrow(() -> new ResourceNotFoundException("gói dịch vụ", req.servicePackageId()));
        String phone = req.phone() == null || req.phone().isBlank() ? (contract == null ? null : contract.getPhone()) : req.phone();

        Booking b = new Booking();
        b.setContract(contract);
        b.setLead(lead);
        b.setCustomerName(req.clientName().trim());
        b.setPhone(phone);
        b.setType(req.type().trim());
        b.setServicePackage(pkg);
        b.setEventDate(req.eventDate());
        b.setEventTime(time);
        b.setVenueAddress(req.venueAddress() == null || req.venueAddress().isBlank() ? null : req.venueAddress().trim());
        b.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        b.getStaff().addAll(assigned);
        b.setCreatedById(user.id());
        boolean approved = CurrentUser.can(Permission.BOOKING_APPROVE);
        if (approved) {
            b.moveTo(BookingStatus.CONFIRMED);
        }
        b = bookings.save(b);
        if (approved) {
            notifications.notify("Lịch hẹn mới 📅", withWork(b));
        } else {
            notifications.notifyUsers(users.findIdsAllowedTo(Permission.BOOKING_APPROVE, CurrentStudio.require()).stream(), user.id(),
                    "Lịch hẹn chờ duyệt ⏳", withWork(b));
        }
        return BookingDto.of(b);
    }

    /** The chosen package must be one of the contract's (CR-14); left empty, the only one, or none when there are several */
    private static ServicePackage contractPackage(Contract contract, UUID chosen) {
        List<ServicePackage> sold = contract.getItems().stream().map(ContractItem::getServicePackage).filter(Objects::nonNull).distinct().toList();
        if (chosen == null) {
            return sold.size() == 1 ? sold.getFirst() : null;
        }
        return sold.stream().filter(p -> p.getId().equals(chosen)).findFirst()
                .orElseThrow(() -> AppException.invalidField("servicePackageId", "Gói dịch vụ không thuộc hợp đồng này"));
    }

    /**
     * Execution status (FN-ADM-CAL-04) along the §1.6 state machine. Without BOOKING_APPROVE the caller may only
     * move bookings they are assigned to, once approved (403). The first booking of an effective contract going IN_PROGRESS starts the contract.
     */
    @Transactional
    public BookingDto updateStatus(UUID id, BookingStatus next, CurrentUser user) {
        if (next == BookingStatus.UPCOMING || next == BookingStatus.CANCELLED) {
            throw AppException.invalidField("status", "Trạng thái phải là CONFIRMED, IN_PROGRESS hoặc COMPLETED");
        }
        Booking b = lock(id);
        boolean approver = CurrentUser.can(Permission.BOOKING_APPROVE);
        // UPCOMING -> IN_PROGRESS would skip the approval too (CR-26)
        if (!approver && b.getStatus() == BookingStatus.UPCOMING) {
            throw AppException.forbidden("FORBIDDEN", "Lịch hẹn đang chờ duyệt");
        }
        boolean approving = b.getStatus() == BookingStatus.UPCOMING;
        if (!approver && !isAssigned(b, user)) {
            throw AppException.forbidden("FORBIDDEN", "Bạn chỉ cập nhật được lịch hẹn được phân công cho mình");
        }
        b.moveTo(next);
        if (approving) {
            notifyPeople(b, user, "Lịch hẹn đã duyệt ✅", withWork(b));
        }
        if (next == BookingStatus.IN_PROGRESS && b.getContract() != null) {
            b.getContract().startWork();
        }
        return BookingDto.of(b);
    }

    /** FN-ADM-CAL-05: cancels a booking that still waits for approval and frees the assets held for it. */
    @Transactional
    public BookingDto reject(UUID id, String reason, CurrentUser user) {
        Booking b = lock(id);
        if (b.getStatus() != BookingStatus.UPCOMING) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION", "Chỉ từ chối được lịch hẹn đang chờ duyệt");
        }
        cancel(b);
        notifyPeople(b, user, "Lịch hẹn bị từ chối ❌", summary(b) + " Lý do: " + reason.trim());
        return BookingDto.of(b);
    }

    /** CR-21: the contract was cancelled, so its bookings from today on that haven't started are too */
    @Transactional
    public void cancelOf(Contract contract, CurrentUser user) {
        for (Booking b : bookings.findByContractForUpdate(contract.getId(), NOT_STARTED, LocalDate.now(clock))) {
            cancel(b);
            notifyPeople(b, user, "Lịch hẹn đã hủy ❌", summary(b) + " Hợp đồng " + contract.getContractNumber() + " đã hủy.");
        }
        reservations.releaseContract(contract.getId());
    }

    /** Frees the items held for the booking and not picked up yet (CR-27) */
    private void cancel(Booking b) {
        b.moveTo(BookingStatus.CANCELLED);
        reservations.releaseBooking(b.getId());
    }

    private Booking lock(UUID id) {
        return bookings.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("lịch hẹn", id));
    }

    /** Whoever created the booking and whoever is assigned to it */
    private void notifyPeople(Booking b, CurrentUser actor, String title, String description) {
        Stream<UUID> assigned = users.findByStaffMemberIdIn(b.getStaff().stream().map(StaffMember::getId).toList()).stream().map(User::getId);
        notifications.notifyUsers(Stream.concat(Stream.ofNullable(b.getCreatedById()), assigned), actor.id(), title, description);
    }

    private static String summary(Booking b) {
        return b.getCustomerName() + " - " + b.getType() + " lúc " + b.getEventTime().format(HH_MM)
                + " ngày " + VndFormatter.date(b.getEventDate()) + ".";
    }

    /** CR-33: the notices that hand out the work carry it last, where the 500-character cut may shorten it */
    private static String withWork(Booking b) {
        return summary(b) + (b.getDescription() == null ? "" : " Việc cần làm: " + b.getDescription());
    }
}
