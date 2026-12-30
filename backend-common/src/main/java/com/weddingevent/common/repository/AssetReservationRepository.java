package com.weddingevent.common.repository;

import com.weddingevent.common.domain.AssetReservation;
import com.weddingevent.common.domain.enums.ReservationStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssetReservationRepository extends JpaRepository<AssetReservation, UUID> {

    /**
     * Reservations of these items that still hold them on {@code from} or later: not cancelled, with the lock window
     * reaching {@code from}, or handed over and not back yet (FN-ADM-ASSET-01/04). By start date.
     */
    @EntityGraph(attributePaths = {"asset", "booking.contract", "contract", "lead", "pickedUpBy"})
    @Query("""
            select r from AssetReservation r
            where r.asset.id in :assetIds
              and r.status <> com.weddingevent.common.domain.enums.ReservationStatus.CANCELLED
              and (r.lockEndDate >= :from or r.status = com.weddingevent.common.domain.enums.ReservationStatus.PICKED_UP)
            order by r.startDate""")
    List<AssetReservation> findActive(@Param("assetIds") Collection<UUID> assetIds, @Param("from") LocalDate from);

    /** Row lock, so two people can't approve, cancel or hand over the same reservation at once */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from AssetReservation r where r.id = :id")
    Optional<AssetReservation> findByIdForUpdate(@Param("id") UUID id);

    /** Held for a booking or contract being cancelled, locked like {@link #findByIdForUpdate} */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<AssetReservation> findByBookingIdAndStatusIn(UUID bookingId, Collection<ReservationStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<AssetReservation> findByContractIdAndStatusIn(UUID contractId, Collection<ReservationStatus> statuses);

    boolean existsByAssetIdAndStatus(UUID assetId, ReservationStatus status);

    @EntityGraph(attributePaths = {"asset", "booking.contract", "contract", "lead", "pickedUpBy"})
    List<AssetReservation> findByAssetIdAndStatusNotOrderByStartDateDesc(UUID assetId, ReservationStatus status);

    @EntityGraph(attributePaths = {"asset", "booking.contract", "contract", "lead", "pickedUpBy"})
    List<AssetReservation> findByBookingIdAndStatusNotOrderByStartDateAsc(UUID bookingId, ReservationStatus status);

    /** Held for the contract directly or through one of its bookings */
    @EntityGraph(attributePaths = {"asset", "booking.contract", "contract", "lead", "pickedUpBy"})
    @Query("""
            select r from AssetReservation r left join r.booking b
            where (r.contract.id = :contractId or b.contract.id = :contractId
                   or r.lead.id = (select c.lead.id from Contract c where c.id = :contractId
                                   and c.status in (com.weddingevent.common.domain.enums.ContractStatus.DRAFT,
                                                    com.weddingevent.common.domain.enums.ContractStatus.DEPOSITED,
                                                    com.weddingevent.common.domain.enums.ContractStatus.IN_PROGRESS)))
              and r.status <> com.weddingevent.common.domain.enums.ReservationStatus.CANCELLED
            order by r.startDate""")
    List<AssetReservation> findOfContract(@Param("contractId") UUID contractId);
}
