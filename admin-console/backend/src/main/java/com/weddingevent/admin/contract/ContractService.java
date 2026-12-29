package com.weddingevent.admin.contract;

import com.weddingevent.admin.booking.BookingService;
import com.weddingevent.admin.booking.BookingService.BookingDto;
import com.weddingevent.admin.crm.CustomerStageSync;
import com.weddingevent.admin.finance.FinanceService.CreateTransactionRequest;
import com.weddingevent.admin.finance.FinanceService;
import com.weddingevent.admin.notification.NotificationService;
import com.weddingevent.admin.security.CurrentStudio;
import com.weddingevent.admin.security.CurrentUser;
import com.weddingevent.admin.staff.StaffService;
import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.ContractEvent;
import com.weddingevent.common.domain.ContractItem;
import com.weddingevent.common.domain.Lead;
import com.weddingevent.common.domain.PaymentTransaction;
import com.weddingevent.common.domain.ServicePackage;
import com.weddingevent.common.domain.StaffMember;
import com.weddingevent.common.domain.StudioSettings;
import com.weddingevent.common.domain.enums.ContractStatus;
import com.weddingevent.common.domain.enums.TransactionType;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.ContractEventRepository;
import com.weddingevent.common.repository.ContractRepository;
import com.weddingevent.common.repository.LeadRepository;
import com.weddingevent.common.repository.PaymentTransactionRepository;
import com.weddingevent.common.repository.ServicePackageRepository;
import com.weddingevent.common.repository.StudioSettingsRepository;
import com.weddingevent.common.support.CodeGenerator.Code;
import com.weddingevent.common.support.CodeGenerator;
import com.weddingevent.common.util.VndFormatter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContractService {

    /** {@code packageName} and {@code features} as agreed, not as the package is today; {@code amount} = after the line's discount (CR-29) */
    public record ContractItemDto(String servicePackageId, String packageName, List<String> features, BigDecimal unitPrice,
            int discountPercent, BigDecimal amount) {
        static ContractItemDto of(ContractItem i) {
            return new ContractItemDto(i.getServicePackage() == null ? null : i.getServicePackage().getId().toString(),
                    i.getPackageName(), i.getFeatures(), i.getUnitPrice(), i.getDiscountPercent(), i.getAmount());
        }
    }

    /**
     * {@code deliveredAt} with {@code remainingAmount > 0}: delivered but still owing ("Đã giao nhưng còn nợ");
     * {@code assigneeName}: who looks after the contract's customer (CR-32), null when nobody does
     */
    public record ContractDto(
            String id, String contractNumber, String customerName, String phone, boolean hasZalo, List<ContractItemDto> items,
            BigDecimal totalAmount, BigDecimal paidAmount, BigDecimal remainingAmount, LocalDate contractDate,
            LocalDate eventDate, String customerAddress, ContractStatus status, String notes, Instant deliveredAt, String assigneeName) {
        static ContractDto of(Contract c) {
            StaffMember assignee = c.getLead() == null ? null : c.getLead().getAssignee();
            return new ContractDto(c.getId().toString(), c.getContractNumber(), c.getCustomerName(), c.getPhone(), c.isHasZalo(),
                    c.getItems().stream().map(ContractItemDto::of).toList(), c.getTotalAmount(), c.getPaidAmount(), c.getRemainingAmount(), c.getContractDate(),
                    c.getEventDate(), c.getCustomerAddress(), c.getStatus(), c.getNotes(), c.getDeliveredAt(),
                    assignee == null ? null : assignee.getFullName());
        }
    }

    /** {@code servicePackageId} is null only when an edit keeps an old line that never had a package */
    public record ContractItemRequest(
            UUID servicePackageId,
            @NotNull @PositiveOrZero @Digits(integer = 13, fraction = 0) BigDecimal unitPrice,
            /** CR-29: whole percent off this line; left out = 0 */
            @Min(0) @Max(100) Integer discountPercent) {

        int discount() {
            return discountPercent == null ? 0 : discountPercent;
        }
    }

    public record CreateContractRequest(
            @NotBlank @Size(max = 100) String customerName,
            @NotBlank @Pattern(regexp = StaffService.VN_PHONE, message = "Số điện thoại không hợp lệ") String phone,
            @NotBlank @Size(max = 255) String customerAddress,
            @NotNull LocalDate eventDate,
            @NotEmpty @Size(max = 20) List<@NotNull @Valid ContractItemRequest> items,
            @NotNull @PositiveOrZero BigDecimal depositAmount,
            Boolean hasZalo,
            @Size(max = 1000) String notes) {}

    /** {@code version} is the one the form was opened with, {@code refundAmount} what the user agreed to give back */
    public record UpdateContractRequest(
            @NotNull Long version,
            @NotBlank @Size(max = 100) String customerName,
            @NotBlank @Pattern(regexp = StaffService.VN_PHONE, message = "Số điện thoại không hợp lệ") String phone,
            @NotBlank @Size(max = 255) String customerAddress,
            @NotNull LocalDate eventDate,
            @NotEmpty @Size(max = 20) List<@NotNull @Valid ContractItemRequest> items,
            @Size(max = 1000) String notes,
            @PositiveOrZero BigDecimal refundAmount) {}

    public record ContractPaymentRequest(
            @NotNull @Positive @Digits(integer = 13, fraction = 0) BigDecimal amount,
            @NotNull LocalDate transactionDate,
            @NotBlank @Size(max = 255) String description) {}

    public record CancelContractRequest(
            @NotNull Long version,
            @NotBlank @Size(max = 200) String reason,
            @NotNull @PositiveOrZero @Digits(integer = 13, fraction = 0) BigDecimal refundAmount) {}

    /** An INCOME, or an EXPENSE that gave money back */
    public record PaymentDto(String code, LocalDate transactionDate, TransactionType type, BigDecimal amount, String description, String recordedBy) {
        static PaymentDto of(PaymentTransaction t) {
            return new PaymentDto(t.getCode(), t.getTransactionDate(), t.getType(), t.getAmount(), t.getDescription(),
                    t.getRecordedBy() == null ? null : t.getRecordedBy().getFullName());
        }
    }

    public record EventDto(Instant at, String actorName, String description) {
        static EventDto of(ContractEvent e) {
            return new EventDto(e.getCreatedAt(), e.getActor() == null ? null : e.getActor().getFullName(), e.getDescription());
        }
    }

    public record ContractDetailDto(ContractDto contract, long version, Instant acceptedAt, Instant shareExpiresAt,
            List<PaymentDto> payments, List<EventDto> history, List<BookingDto> bookings) {}

    public record Document(String fileName, byte[] content) {}

    private final ContractRepository contracts;
    private final ServicePackageRepository packages;
    private final LeadRepository leads;
    private final StudioSettingsRepository settings;
    private final FinanceService finance;
    private final NotificationService notifications;
    private final ContractDocumentRenderer renderer;
    private final CodeGenerator codes;
    private final CustomerStageSync stages;
    private final BookingService bookings;
    private final ContractHistory history;
    private final ContractEventRepository events;
    private final PaymentTransactionRepository transactions;
    private final Clock clock;

    public ContractService(ContractRepository contracts, ServicePackageRepository packages, LeadRepository leads,
            StudioSettingsRepository settings, FinanceService finance, NotificationService notifications,
            ContractDocumentRenderer renderer, CodeGenerator codes,
            CustomerStageSync stages, BookingService bookings, ContractHistory history, ContractEventRepository events,
            PaymentTransactionRepository transactions, Clock clock) {
        this.contracts = contracts;
        this.packages = packages;
        this.leads = leads;
        this.settings = settings;
        this.finance = finance;
        this.notifications = notifications;
        this.stages = stages;
        this.bookings = bookings;
        this.history = history;
        this.events = events;
        this.transactions = transactions;
        this.renderer = renderer;
        this.codes = codes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ContractDto> list() {
        return contracts.findAllByOrderByContractDateDescCreatedAtDesc().stream().map(ContractDto::of).toList();
    }

    @Transactional(readOnly = true)
    public ContractDetailDto detail(UUID id, CurrentUser user) {
        Contract c = require(id);
        return new ContractDetailDto(ContractDto.of(c), c.getVersion(), c.getAcceptedAt(), c.getShareExpiresAt(),
                transactions.findPayments(id, FinanceService.REFUND_CATEGORY).stream().map(PaymentDto::of).toList(),
                events.findByContractIdOrderBySeqDesc(id).stream().map(EventDto::of).toList(), bookings.ofContract(id, user));
    }

    /**
     * Creates the contract for the CRM customer with the same phone. A deposit is booked into the cash book, which
     * makes the contract effective (DEPOSITED) and moves the customer to IN_PROGRESS; without one it stays a draft
     * and the customer keeps their stage (FN-ADM-CRM-03).
     */
    @Transactional
    public ContractDto create(CreateContractRequest req) {
        LocalDate today = LocalDate.now(clock);
        if (req.eventDate().isBefore(today)) {
            throw AppException.badRequest("BAD_REQUEST", "Ngày cưới không được trước ngày hôm nay");
        }
        Lead lead = leads.findFirstByPhoneOrderByCreatedAtDesc(req.phone()).orElse(null);

        Contract c = new Contract();
        useItems(c, req.items());
        if (req.depositAmount().compareTo(c.getTotalAmount()) > 0) {
            throw AppException.badRequest("DEPOSIT_EXCEEDS_TOTAL", "Tiền cọc không được lớn hơn tổng giá trị hợp đồng");
        }
        c.setContractNumber(codes.next(Code.CONTRACT, CurrentStudio.require()));
        c.setLead(lead);
        c.setCustomerName(req.customerName().trim());
        c.setPhone(req.phone());
        c.setHasZalo(req.hasZalo() != null ? req.hasZalo() : lead == null || lead.isHasZalo());
        c.setContractDate(today);
        c.setEventDate(req.eventDate());
        c.setCustomerAddress(req.customerAddress().trim());
        c.setNotes(blankToNull(req.notes()));
        c = contracts.save(c);
        history.add(c, "Tạo hợp đồng: " + describe(c.getItems()) + ", tổng " + VndFormatter.vnd(c.getTotalAmount()));

        if (req.depositAmount().signum() > 0) {
            finance.record(TransactionType.INCOME, req.depositAmount(), FinanceService.CONTRACT_INCOME_CATEGORY,
                    "Thanh toán cọc hợp đồng " + c.getContractNumber() + " - " + c.getCustomerName(), c, today);
        }
        notifications.notify("Hợp đồng mới 📄", "Đã tạo hợp đồng " + c.getContractNumber() + " cho " + c.getCustomerName()
                + " (" + VndFormatter.vnd(c.getTotalAmount()) + ").");
        return ContractDto.of(c);
    }

    /**
     * CR-21: everything can change until the contract is closed, packages included. A total below the paid amount needs
     * the exact refund confirmed (409 REFUND_NOT_CONFIRMED). A real change clears the customer's agreement and revokes
     * the link: a page they still have open must not agree to terms they haven't seen.
     */
    @Transactional
    public ContractDto update(UUID id, UpdateContractRequest req) {
        Contract c = require(id);
        if (c.isClosed()) {
            throw AppException.conflict("CONTRACT_LOCKED", "Hợp đồng đã hoàn thành hoặc đã hủy, không sửa được");
        }
        requireVersion(c, req.version());

        List<String> changes = new ArrayList<>();
        change(changes, "Tên khách", c.getCustomerName(), req.customerName().trim(), c::setCustomerName);
        change(changes, "SĐT", c.getPhone(), req.phone(), c::setPhone);
        change(changes, "Địa chỉ", c.getCustomerAddress(), req.customerAddress().trim(), c::setCustomerAddress);
        if (!req.eventDate().equals(c.getEventDate())) {
            change(changes, "Ngày cưới", VndFormatter.date(c.getEventDate()), VndFormatter.date(req.eventDate()), date -> c.setEventDate(req.eventDate()));
        }
        String notes = blankToNull(req.notes());
        if (!Objects.equals(c.getNotes(), notes)) {
            c.setNotes(notes);
            changes.add("Ghi chú đã sửa");
        }

        List<ContractItem> before = List.copyOf(c.getItems());
        BigDecimal totalBefore = c.getTotalAmount();
        useItems(c, req.items());
        if (!before.equals(c.getItems())) {
            changes.add("Gói: " + describe(before) + " → " + describe(c.getItems()));
        }
        if (totalBefore.compareTo(c.getTotalAmount()) != 0) {
            changes.add("Tổng: " + VndFormatter.vnd(totalBefore) + " → " + VndFormatter.vnd(c.getTotalAmount()));
        }
        BigDecimal refund = c.getRemainingAmount().negate().max(BigDecimal.ZERO);
        if (refund.compareTo(req.refundAmount() == null ? BigDecimal.ZERO : req.refundAmount()) != 0) {
            throw AppException.conflict("REFUND_NOT_CONFIRMED", "Số tiền cần hoàn cho khách là " + VndFormatter.vnd(refund) + ", vui lòng xác nhận lại");
        }
        if (refund.signum() > 0) {
            finance.refund(c, refund, "Hoàn tiền do đổi gói hợp đồng " + c.getContractNumber() + " - " + c.getCustomerName());
            changes.add("hoàn khách " + VndFormatter.vnd(refund));
        }

        if (!changes.isEmpty()) {
            if (c.getAcceptedAt() != null) {
                c.clearAcceptance();
                changes.add("khách cần đồng ý lại");
            }
            c.revokeLink();
            history.add(c, "Sửa hợp đồng. " + String.join("; ", changes));
            stages.contractChanged(c);
        }
        return ContractDto.of(c);
    }

    /** CR-21: same rules as the cash book, without needing access to it */
    @Transactional
    public ContractDto pay(UUID id, ContractPaymentRequest req) {
        finance.create(new CreateTransactionRequest(TransactionType.INCOME, req.amount(), FinanceService.CONTRACT_INCOME_CATEGORY,
                req.description(), id, req.transactionDate(), null));
        return ContractDto.of(require(id));
    }

    /** CR-21: gives back what was agreed, cancels the bookings to come, revokes the link and updates the customer's stage. */
    @Transactional
    public ContractDto cancel(UUID id, CancelContractRequest req, CurrentUser user) {
        Contract c = require(id);
        requireVersion(c, req.version());
        BigDecimal refund = req.refundAmount();
        if (refund.compareTo(c.getPaidAmount()) > 0) {
            throw AppException.badRequest("REFUND_EXCEEDS_PAID",
                    "Số tiền hoàn không được lớn hơn số khách đã trả (" + VndFormatter.vnd(c.getPaidAmount()) + ")");
        }
        if (refund.signum() > 0 && !c.isClosed()) {
            finance.refund(c, refund, "Hoàn tiền do hủy hợp đồng " + c.getContractNumber() + " - " + c.getCustomerName());
        }
        c.cancel();
        bookings.cancelOf(c, user);
        stages.contractChanged(c);
        String outcome = "Lý do: " + req.reason().trim() + ". Hoàn khách " + VndFormatter.vnd(refund);
        history.add(c, "Hủy hợp đồng. " + outcome);
        notifications.notify("Hợp đồng đã hủy ❌", "Hợp đồng " + c.getContractNumber() + " của " + c.getCustomerName() + " đã hủy. " + outcome + ".");
        return ContractDto.of(c);
    }

    /** "Xác nhận bàn giao" (FN-ADM-CONTR-02): completes the contract if it is paid in full, otherwise it keeps the debt. */
    @Transactional
    public ContractDto deliver(UUID id) {
        Contract c = require(id);
        c.deliver(clock.instant());
        history.add(c, "Xác nhận bàn giao" + (c.isPaidInFull() ? "" : ", còn nợ " + VndFormatter.vnd(c.getRemainingAmount())));
        stages.contractChanged(c);
        notifications.notify("Đã bàn giao hợp đồng 🎁", c.isPaidInFull()
                ? "Hợp đồng " + c.getContractNumber() + " của " + c.getCustomerName() + " đã bàn giao và hoàn thành."
                : "Hợp đồng " + c.getContractNumber() + " đã giao nhưng còn nợ " + VndFormatter.vnd(c.getRemainingAmount()) + ".");
        return ContractDto.of(c);
    }

    @Transactional(readOnly = true)
    public String previewHtml(UUID id) {
        return renderer.html(require(id), studio());
    }

    @Transactional(readOnly = true)
    public Document exportPdf(UUID id) {
        Contract c = require(id);
        return new Document(c.getContractNumber() + ".pdf", renderer.pdf(c, studio()));
    }

    /** Lines for a package the contract already has keep the agreed name and benefits; the others copy the package as it is now */
    private void useItems(Contract c, List<ContractItemRequest> lines) {
        List<ContractItem> agreed = new ArrayList<>(c.getItems());
        List<ContractItem> items = lines.stream().map(line -> toItem(line, agreed)).toList();
        // Same lines, same order: nothing to write
        if (!items.equals(List.copyOf(c.getItems()))) {
            c.useItems(items);
        }
        if (c.getTotalAmount().signum() == 0) {
            throw AppException.invalidField("items", "Tổng giá trị hợp đồng phải lớn hơn 0");
        }
    }

    private ContractItem toItem(ContractItemRequest line, List<ContractItem> agreed) {
        for (ContractItem item : agreed) {
            UUID packageId = item.getServicePackage() == null ? null : item.getServicePackage().getId();
            if (Objects.equals(packageId, line.servicePackageId())) {
                agreed.remove(item);
                return item.withPrice(line.unitPrice(), line.discount());
            }
        }
        if (line.servicePackageId() == null) {
            throw AppException.invalidField("items", "Vui lòng chọn gói dịch vụ");
        }
        ServicePackage pkg = packages.findByIdAndStudioId(line.servicePackageId(), CurrentStudio.require())
                .orElseThrow(() -> new ResourceNotFoundException("gói dịch vụ", line.servicePackageId()));
        return new ContractItem(pkg, line.unitPrice(), line.discount());
    }

    private static String describe(List<ContractItem> items) {
        return items.stream().map(i -> i.getPackageName() + " (" + priceOf(i) + ")").collect(Collectors.joining(", "));
    }

    /** "10.000.000đ", or "10.000.000đ −15% = 8.500.000đ" for a discounted line (CR-29); the contract print uses it too */
    static String priceOf(ContractItem i) {
        return i.getDiscountPercent() == 0 ? VndFormatter.vnd(i.getUnitPrice())
                : VndFormatter.vnd(i.getUnitPrice()) + " −" + i.getDiscountPercent() + "% = " + VndFormatter.vnd(i.getAmount());
    }

    private static void change(List<String> changes, String label, String before, String after, Consumer<String> set) {
        if (!after.equals(before)) {
            set.accept(after);
            changes.add(label + ": " + (before == null || before.isEmpty() ? "(trống)" : before) + " → " + after);
        }
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    /** Someone edited the contract or recorded a payment since the caller opened it */
    private static void requireVersion(Contract c, long seen) {
        if (c.getVersion() != seen) {
            throw AppException.conflict("CONCURRENT_MODIFICATION", "Dữ liệu vừa được người khác cập nhật, vui lòng tải lại");
        }
    }

    private Contract require(UUID id) {
        return contracts.findById(id).orElseThrow(() -> new ResourceNotFoundException("hợp đồng", id));
    }

    private StudioSettings studio() {
        return settings.findById(CurrentStudio.require()).orElseGet(StudioSettings::new);
    }
}
