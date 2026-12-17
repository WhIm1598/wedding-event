package com.weddingevent.admin.contract;

import com.weddingevent.admin.crm.CustomerStageSync;
import com.weddingevent.admin.finance.FinanceService;
import com.weddingevent.admin.notification.NotificationService;
import com.weddingevent.admin.security.CurrentStudio;
import com.weddingevent.admin.staff.StaffService;
import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.ContractItem;
import com.weddingevent.common.domain.Lead;
import com.weddingevent.common.domain.ServicePackage;
import com.weddingevent.common.domain.StudioSettings;
import com.weddingevent.common.domain.enums.ContractStatus;
import com.weddingevent.common.domain.enums.TransactionType;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.ContractRepository;
import com.weddingevent.common.repository.LeadRepository;
import com.weddingevent.common.repository.ServicePackageRepository;
import com.weddingevent.common.repository.StudioSettingsRepository;
import com.weddingevent.common.support.CodeGenerator.Code;
import com.weddingevent.common.support.CodeGenerator;
import com.weddingevent.common.util.VndFormatter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContractService {

    /** {@code packageName} and {@code features} as agreed, not as the package is today */
    public record ContractItemDto(String servicePackageId, String packageName, List<String> features, BigDecimal unitPrice) {
        static ContractItemDto of(ContractItem i) {
            return new ContractItemDto(i.getServicePackage() == null ? null : i.getServicePackage().getId().toString(),
                    i.getPackageName(), i.getFeatures(), i.getUnitPrice());
        }
    }

    /** {@code deliveredAt} with {@code remainingAmount > 0}: delivered but still owing ("Đã giao nhưng còn nợ") */
    public record ContractDto(
            String id, String contractNumber, String customerName, String phone, boolean hasZalo, List<ContractItemDto> items,
            BigDecimal totalAmount, BigDecimal paidAmount, BigDecimal remainingAmount, LocalDate contractDate,
            LocalDate eventDate, String customerAddress, ContractStatus status, String notes, Instant deliveredAt) {
        static ContractDto of(Contract c) {
            return new ContractDto(c.getId().toString(), c.getContractNumber(), c.getCustomerName(), c.getPhone(), c.isHasZalo(),
                    c.getItems().stream().map(ContractItemDto::of).toList(), c.getTotalAmount(), c.getPaidAmount(), c.getRemainingAmount(), c.getContractDate(),
                    c.getEventDate(), c.getCustomerAddress(), c.getStatus(), c.getNotes(), c.getDeliveredAt());
        }
    }

    public record ContractItemRequest(
            @NotNull UUID servicePackageId,
            @NotNull @PositiveOrZero @Digits(integer = 13, fraction = 0) BigDecimal unitPrice) {}

    public record CreateContractRequest(
            @NotBlank @Size(max = 100) String customerName,
            @NotBlank @Pattern(regexp = StaffService.VN_PHONE, message = "Số điện thoại không hợp lệ") String phone,
            @NotBlank @Size(max = 255) String customerAddress,
            @NotNull LocalDate eventDate,
            @NotEmpty @Size(max = 20) List<@NotNull @Valid ContractItemRequest> items,
            @NotNull @PositiveOrZero BigDecimal depositAmount,
            Boolean hasZalo,
            @Size(max = 1000) String notes) {}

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
    private final Clock clock;

    public ContractService(ContractRepository contracts, ServicePackageRepository packages, LeadRepository leads,
            StudioSettingsRepository settings, FinanceService finance, NotificationService notifications,
            ContractDocumentRenderer renderer, CodeGenerator codes,
            CustomerStageSync stages, Clock clock) {
        this.contracts = contracts;
        this.packages = packages;
        this.leads = leads;
        this.settings = settings;
        this.finance = finance;
        this.notifications = notifications;
        this.stages = stages;
        this.renderer = renderer;
        this.codes = codes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ContractDto> list() {
        return contracts.findAllByOrderByContractDateDescCreatedAtDesc().stream().map(ContractDto::of).toList();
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
        c.useItems(req.items().stream().map(this::toItem).toList());
        if (c.getTotalAmount().signum() == 0) {
            throw AppException.invalidField("items", "Tổng giá trị hợp đồng phải lớn hơn 0");
        }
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
        c.setNotes(req.notes() == null || req.notes().isBlank() ? null : req.notes().trim());
        c = contracts.save(c);

        if (req.depositAmount().signum() > 0) {
            finance.record(TransactionType.INCOME, req.depositAmount(), "Doanh thu HĐ",
                    "Thanh toán cọc hợp đồng " + c.getContractNumber() + " - " + c.getCustomerName(), c, today);
        }
        notifications.notify("Hợp đồng mới 📄", "Đã tạo hợp đồng " + c.getContractNumber() + " cho " + c.getCustomerName()
                + " (" + VndFormatter.vnd(c.getTotalAmount()) + ").");
        return ContractDto.of(c);
    }

    /** "Xác nhận bàn giao" (FN-ADM-CONTR-02): completes the contract if it is paid in full, otherwise it keeps the debt. */
    @Transactional
    public ContractDto deliver(UUID id) {
        Contract c = require(id);
        c.deliver(clock.instant());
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

    private ContractItem toItem(ContractItemRequest line) {
        ServicePackage pkg = packages.findByIdAndStudioId(line.servicePackageId(), CurrentStudio.require())
                .orElseThrow(() -> new ResourceNotFoundException("gói dịch vụ", line.servicePackageId()));
        return new ContractItem(pkg, line.unitPrice());
    }

    private Contract require(UUID id) {
        return contracts.findById(id).orElseThrow(() -> new ResourceNotFoundException("hợp đồng", id));
    }

    private StudioSettings studio() {
        return settings.findById(CurrentStudio.require()).orElseGet(StudioSettings::new);
    }
}
