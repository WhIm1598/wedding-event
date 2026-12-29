package com.weddingevent.admin.crm;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.weddingevent.admin.booking.BookingService;
import com.weddingevent.admin.booking.BookingService.BookingDto;
import com.weddingevent.admin.notification.NotificationService;
import com.weddingevent.admin.security.CurrentUser;
import com.weddingevent.admin.staff.StaffService;
import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.Lead;
import com.weddingevent.common.domain.LeadActivity;
import com.weddingevent.common.domain.StaffMember;
import com.weddingevent.common.domain.User;
import com.weddingevent.common.domain.enums.ActivityChannel;
import com.weddingevent.common.domain.enums.ContractStatus;
import com.weddingevent.common.domain.enums.Permission;
import com.weddingevent.common.domain.enums.LeadStage;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.ContractRepository;
import com.weddingevent.common.repository.LeadActivityRepository;
import com.weddingevent.common.repository.LeadRepository;
import com.weddingevent.common.repository.StaffRepository;
import com.weddingevent.common.repository.UserRepository;
import com.weddingevent.common.util.VndFormatter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRM pipeline (FN-ADM-CRM-01), the customer's profile and timeline (FN-ADM-CRM-02), who looks after whom (CR-25). */
@Service
public class CustomerService {

    public record ContractRefDto(String id, String contractNumber, ContractStatus status, BigDecimal totalAmount,
            BigDecimal paidAmount, LocalDate eventDate) {
        static ContractRefDto of(Contract c) {
            return new ContractRefDto(c.getId().toString(), c.getContractNumber(), c.getStatus(), c.getTotalAmount(),
                    c.getPaidAmount(), c.getEventDate());
        }
    }

    public record LeadDto(String id, String name, String phone, boolean hasZalo, String interest, LeadStage stage, LocalDate createdAt,
            LocalDate eventDate, String assigneeId, String assigneeName, ContractRefDto contract, int contractCount) {}

    public record ActivityDto(String id, ActivityChannel channel, String content, String actorName, Instant createdAt) {
        static ActivityDto of(LeadActivity a) {
            return new ActivityDto(a.getId().toString(), a.getChannel(), a.getContent(),
                    a.getActor() == null ? null : a.getActor().getFullName(), a.getCreatedAt());
        }
    }

    public record CustomerDto(@JsonUnwrapped LeadDto lead, List<ContractRefDto> contracts, List<BookingDto> bookings,
            List<ActivityDto> activities) {}

    public record CustomerRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Pattern(regexp = StaffService.VN_PHONE, message = "Số điện thoại không hợp lệ") String phone,
            Boolean hasZalo,
            @Size(max = 200) String interest) {}

    public record AssignRequest(UUID assigneeId) {}

    public enum ContactChannel { CALL, ZALO, MEETING, NOTE }

    public record ActivityRequest(@NotNull ContactChannel channel, @NotBlank @Size(max = 500) String content) {}

    /** Stages that only exist once the customer has signed (§1.6) */
    private static final EnumSet<LeadStage> CONTRACT_STAGES = EnumSet.of(LeadStage.IN_PROGRESS, LeadStage.COMPLETED);
    private static final EnumSet<LeadStage> BEFORE_DEPOSIT = EnumSet.of(LeadStage.NEW_LEAD, LeadStage.IN_CONSULTATION, LeadStage.AWAITING_DEPOSIT);

    private final LeadRepository leads;
    private final ContractRepository contracts;
    private final StaffRepository staff;
    private final UserRepository users;
    private final LeadActivityRepository activities;
    private final LeadTimeline timeline;
    private final BookingService bookings;
    private final NotificationService notifications;
    private final Clock clock;

    public CustomerService(LeadRepository leads, ContractRepository contracts, StaffRepository staff, UserRepository users,
            LeadActivityRepository activities, LeadTimeline timeline, BookingService bookings, NotificationService notifications,
            Clock clock) {
        this.leads = leads;
        this.contracts = contracts;
        this.staff = staff;
        this.users = users;
        this.activities = activities;
        this.timeline = timeline;
        this.bookings = bookings;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<LeadDto> pipeline(boolean includeLost) {
        return toDtos(includeLost ? leads.findAllByOrderByCreatedAtDesc() : leads.findByStageNotOrderByCreatedAtDesc(LeadStage.LOST));
    }

    @Transactional(readOnly = true)
    public CustomerDto profile(UUID id, CurrentUser user) {
        Lead lead = find(id);
        List<Contract> theirs = contracts.findByLeadIdInOrderByCreatedAtDesc(List.of(id));
        return new CustomerDto(toDto(lead, theirs), theirs.stream().map(ContractRefDto::of).toList(), bookings.ofCustomer(id, user),
                activities.findByLeadIdOrderBySeqDesc(id).stream().map(ActivityDto::of).toList());
    }

    /** The creator looks after the new customer, when their account has a staff profile */
    @Transactional
    public LeadDto create(CustomerRequest req, CurrentUser user) {
        Lead lead = new Lead();
        fill(lead, req);
        lead.setAssignee(user.staffMemberId() == null ? null : staff.getReferenceById(user.staffMemberId()));
        leads.save(lead);
        timeline.add(lead, ActivityChannel.SYSTEM, "Tạo khách" + (req.interest() == null || req.interest().isBlank() ? "" : ", nhu cầu: " + req.interest().trim()));
        return toDto(lead, List.of());
    }

    @Transactional
    public LeadDto update(UUID id, CustomerRequest req) {
        Lead lead = find(id);
        fill(lead, req);
        return toDtos(List.of(lead)).getFirst();
    }

    @Transactional
    public LeadDto moveTo(UUID id, LeadStage stage, CurrentUser user) {
        Lead lead = find(id);
        StaffMember assignee = lead.getAssignee();
        // CR-35: someone else's customer is theirs to move, unless the caller hands customers over (managers do)
        if (assignee != null && !assignee.getId().equals(user.staffMemberId()) && !CurrentUser.can(Permission.CUSTOMER_ASSIGN)) {
            throw AppException.forbidden("FORBIDDEN", "Khách này do " + assignee.getFullName() + " phụ trách");
        }
        // CR-35: a deposit was paid, so the stages before it are over; cancelling the contract is the way back
        if (BEFORE_DEPOSIT.contains(stage) && stage != lead.getStage()
                && contracts.existsByLeadIdAndStatusIn(id, EnumSet.of(ContractStatus.DEPOSITED, ContractStatus.IN_PROGRESS, ContractStatus.COMPLETED))) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION", "Khách đã đặt cọc, không chuyển về giai đoạn trước khi cọc được");
        }
        if (CONTRACT_STAGES.contains(stage) && stage != lead.getStage() && !contracts.existsByLeadIdAndStatusNot(id, ContractStatus.CANCELLED)) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION",
                    "Khách hàng chưa có hợp đồng, hãy tạo hợp đồng trước khi chuyển sang giai đoạn này");
        }
        timeline.moveTo(lead, stage, null);
        return toDtos(List.of(lead)).getFirst();
    }

    /** Hands the customer to someone (Sale → Leader); they are told what the customer wants */
    @Transactional
    public LeadDto assign(UUID id, UUID assigneeId, CurrentUser user) {
        Lead lead = find(id);
        StaffMember next = assigneeId == null ? null : staff.findById(assigneeId).orElseThrow(() -> new ResourceNotFoundException("nhân sự", assigneeId));
        if (!Objects.equals(lead.getAssignee() == null ? null : lead.getAssignee().getId(), assigneeId)) {
            lead.setAssignee(next);
            timeline.add(lead, ActivityChannel.SYSTEM, next == null ? "Bỏ người phụ trách" : "Giao cho " + next.getFullName());
            if (next != null) {
                LeadDto dto = toDtos(List.of(lead)).getFirst();
                String details = Stream.of(lead.getName() + " · " + lead.getPhone(),
                                lead.getInterest() == null ? null : "nhu cầu: " + lead.getInterest(),
                                dto.eventDate() == null ? null : "ngày cưới " + VndFormatter.date(dto.eventDate()))
                        .filter(Objects::nonNull).collect(Collectors.joining(" · "));
                notifications.notifyUsers(users.findByStaffMemberId(next.getId()).map(User::getId).stream(), user.id(),
                        "Bạn được giao khách 👤", details);
                return dto;
            }
        }
        return toDtos(List.of(lead)).getFirst();
    }

    @Transactional
    public ActivityDto note(UUID id, ActivityRequest req) {
        return ActivityDto.of(timeline.add(find(id), ActivityChannel.valueOf(req.channel().name()), req.content().trim()));
    }

    private Lead find(UUID id) {
        return leads.findById(id).orElseThrow(() -> new ResourceNotFoundException("khách hàng", id));
    }

    private static void fill(Lead lead, CustomerRequest req) {
        lead.setName(req.name().trim());
        lead.setPhone(req.phone());
        lead.setHasZalo(Boolean.TRUE.equals(req.hasZalo()));
        lead.setInterest(req.interest() == null || req.interest().isBlank() ? null : req.interest().trim());
    }

    private List<LeadDto> toDtos(List<Lead> found) {
        Map<UUID, List<Contract>> byLead = contracts.findByLeadIdInOrderByCreatedAtDesc(found.stream().map(Lead::getId).toList()).stream()
                .collect(Collectors.groupingBy(c -> c.getLead().getId()));
        return found.stream().map(l -> toDto(l, byLead.getOrDefault(l.getId(), List.of()))).toList();
    }

    /**
     * {@code theirs} newest first. The main contract gives the wedding date: the next one from today, else the latest past
     * one; without dates, the newest contract. Cancelled contracts don't count.
     */
    private LeadDto toDto(Lead l, List<Contract> theirs) {
        LocalDate today = LocalDate.now(clock);
        List<Contract> live = theirs.stream().filter(c -> c.getStatus() != ContractStatus.CANCELLED).toList();
        Contract main = live.stream().filter(c -> c.getEventDate() != null && !c.getEventDate().isBefore(today))
                .min(Comparator.comparing(Contract::getEventDate))
                .or(() -> live.stream().filter(c -> c.getEventDate() != null).max(Comparator.comparing(Contract::getEventDate)))
                .orElse(live.isEmpty() ? null : live.getFirst());
        LocalDate created = l.getCreatedAt() == null ? today : l.getCreatedAt().atZone(clock.getZone()).toLocalDate();
        StaffMember a = l.getAssignee();
        return new LeadDto(l.getId().toString(), l.getName(), l.getPhone(), l.isHasZalo(), l.getInterest(), l.getStage(), created,
                main == null ? null : main.getEventDate(), a == null ? null : a.getId().toString(), a == null ? null : a.getFullName(),
                main == null ? null : ContractRefDto.of(main), live.size());
    }
}
