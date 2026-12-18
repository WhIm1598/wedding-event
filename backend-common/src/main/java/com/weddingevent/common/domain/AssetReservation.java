package com.weddingevent.common.domain;

import com.weddingevent.common.domain.enums.ReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * A rental of an asset. {@code lockEndDate = rentalEndDate + maintenance buffer}; two reservations
 * of the same asset may not overlap on [startDate, lockEndDate] (FN-ADM-ASSET-01).
 */
@Getter
@Setter
@Entity
@Table(name = "asset_reservations")
public class AssetReservation extends StudioOwnedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    /** At most one of booking, contract and lead is set (CR-27); null on old rows */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id")
    private Contract contract;

    /** A customer renting without a session or contract */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_id")
    private Lead lead;

    @Column(name = "created_by")
    private UUID createdById;

    @Column(name = "picked_up_at")
    private Instant pickedUpAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "picked_up_by")
    private User pickedUpBy;

    @Column(name = "return_note")
    private String returnNote;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "lock_end_date", nullable = false)
    private LocalDate lockEndDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status = ReservationStatus.CONFIRMED;
}
