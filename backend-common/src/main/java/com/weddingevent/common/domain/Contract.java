package com.weddingevent.common.domain;

import com.weddingevent.common.domain.enums.ContractStatus;
import com.weddingevent.common.exception.AppException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Service contract (FN-ADM-CONTR-01). Optimistic locking protects concurrent payments. */
@Getter
@Setter
@Entity
@Table(name = "contracts")
public class Contract extends StudioOwnedEntity {

    /** e.g. HD-102 */
    @Column(name = "contract_number", nullable = false)
    private String contractNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_id")
    private Lead lead;

    @Column(name = "customer_name", nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String phone;

    @Column(name = "has_zalo", nullable = false)
    private boolean hasZalo;

    /** The packages sold, at least one; {@link #useItems} keeps the total in step */
    @ElementCollection
    @CollectionTable(name = "contract_items", joinColumns = @JoinColumn(name = "contract_id"))
    @OrderColumn(name = "position")
    private List<ContractItem> items = new ArrayList<>();

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 0)
    private BigDecimal totalAmount;

    /** Sum of INCOME transactions linked to this contract, less what was given back (GLOSSARY: Paid Amount; the spec's deposit_amount) */
    @Column(name = "paid_amount", nullable = false, precision = 15, scale = 0)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "remaining_amount", nullable = false, precision = 15, scale = 0)
    private BigDecimal remainingAmount;

    @Column(name = "contract_date", nullable = false)
    private LocalDate contractDate;

    /** The wedding day, or the day the items are used for a rental-only contract; null only on contracts before CR-01 */
    @Column(name = "event_date")
    private LocalDate eventDate;

    /** Null only on contracts before CR-01 */
    @Column(name = "customer_address")
    private String customerAddress;

    @Column(name = "pdf_file_url")
    private String pdfFileUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContractStatus status = ContractStatus.DRAFT;

    private String notes;

    /** When the studio confirmed handing over everything (FN-ADM-CONTR-02 "Xác nhận bàn giao") */
    @Column(name = "delivered_at")
    private Instant deliveredAt;

    /** SHA-256 (hex) of the public link token (FN-PUB-CONTR-01); null = no link */
    @Column(name = "public_token_hash")
    private String publicTokenHash;

    @Column(name = "share_expires_at")
    private Instant shareExpiresAt;

    /** The customer pressed "Tôi đã đọc và đồng ý" on the public page */
    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "accepted_ip")
    private String acceptedIp;

    @Column(name = "accepted_user_agent")
    private String acceptedUserAgent;

    @Version
    private long version;

    /** Sets the lines; the total is always their sum (CR-14) */
    public void useItems(List<ContractItem> lines) {
        items.clear();
        items.addAll(lines);
        totalAmount = lines.stream().map(ContractItem::getUnitPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        remainingAmount = totalAmount.subtract(paidAmount);
        completeIfDone();
    }

    /** Money given back to the customer (CR-21) */
    public void refund(BigDecimal amount) {
        paidAmount = paidAmount.subtract(amount);
        remainingAmount = totalAmount.subtract(paidAmount);
        completeIfDone();
    }

    /** Nothing about it changes any more */
    public boolean isClosed() {
        return status == ContractStatus.COMPLETED || status == ContractStatus.CANCELLED;
    }

    /** CR-21: the customer owes nothing more and the public link stops working; 409 INVALID_STATUS_TRANSITION once closed. */
    public void cancel() {
        if (isClosed()) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION", "Không hủy được hợp đồng đã hoàn thành hoặc đã hủy");
        }
        status = ContractStatus.CANCELLED;
        remainingAmount = BigDecimal.ZERO;
        revokeLink();
    }

    public void revokeLink() {
        publicTokenHash = null;
        shareExpiresAt = null;
    }

    /** The customer agreed to something that has changed since */
    public void clearAcceptance() {
        acceptedAt = null;
        acceptedIp = null;
        acceptedUserAgent = null;
    }

    /**
     * Applies an incoming payment (FN-ADM-FIN-01). The first payment makes a draft effective (DEPOSITED); paying in
     * full completes the contract only once it has been delivered (§1.6).
     */
    public void applyPayment(BigDecimal amount) {
        paidAmount = paidAmount.add(amount);
        remainingAmount = totalAmount.subtract(paidAmount).max(BigDecimal.ZERO);
        if (status == ContractStatus.DRAFT) {
            status = ContractStatus.DEPOSITED;
        }
        completeIfDone();
    }

    /** The first booking of an effective contract started (FN-ADM-CAL-04): DEPOSITED → IN_PROGRESS. */
    public void startWork() {
        if (status == ContractStatus.DEPOSITED) {
            status = ContractStatus.IN_PROGRESS;
        }
    }

    /**
     * Records the hand-over; 409 INVALID_STATUS_TRANSITION unless effective and not yet delivered.
     * DEPOSITED counts: a rental-only contract (e.g. dress hire) has no booking to start it.
     */
    public void deliver(Instant at) {
        if ((status != ContractStatus.DEPOSITED && status != ContractStatus.IN_PROGRESS) || deliveredAt != null) {
            throw AppException.conflict("INVALID_STATUS_TRANSITION",
                    "Chỉ xác nhận bàn giao được hợp đồng đã đặt cọc và chưa bàn giao");
        }
        deliveredAt = at;
        completeIfDone();
    }

    /** GLOSSARY: Paid in Full — a payment state, not the contract's completion */
    public boolean isPaidInFull() {
        return remainingAmount.signum() == 0;
    }

    private void completeIfDone() {
        if (isPaidInFull() && deliveredAt != null) {
            status = ContractStatus.COMPLETED;
        }
    }
}
