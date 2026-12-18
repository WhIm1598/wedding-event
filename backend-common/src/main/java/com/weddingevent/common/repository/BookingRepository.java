package com.weddingevent.common.repository;

import com.weddingevent.common.domain.Booking;
import com.weddingevent.common.domain.enums.BookingStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    @EntityGraph(attributePaths = {"staff", "servicePackage", "contract"})
    List<Booking> findByEventDateBetweenOrderByEventDateAscEventTimeAsc(LocalDate from, LocalDate to);

    @EntityGraph(attributePaths = {"staff", "servicePackage", "contract"})
    @Query("""
            select distinct b from Booking b left join b.staff s
            where (s.id = :staffId or b.createdById = :userId) and b.eventDate between :from and :to
            order by b.eventDate, b.eventTime""")
    List<Booking> findVisibleToStaffBetween(@Param("staffId") UUID staffId, @Param("userId") UUID userId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** The contract's sessions, cancelled ones too (CR-15) */
    @EntityGraph(attributePaths = {"staff", "servicePackage", "contract"})
    List<Booking> findByContractIdOrderByEventDateAscEventTimeAsc(UUID contractId);

    /** CR-25: the customer's bookings, directly or through one of their contracts */
    @Query("select b from Booking b left join b.contract c where b.lead.id = :leadId or c.lead.id = :leadId order by b.eventDate, b.eventTime")
    List<Booking> findOfLead(@Param("leadId") UUID leadId);

    /** Row lock, so approving and rejecting at the same time can't both succeed (FN-ADM-CAL-05) */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") UUID id);

    /** Not-yet-held bookings of a cancelled contract, locked like {@link #findByIdForUpdate} (CR-21) */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.contract.id = :contractId and b.status in :statuses and b.eventDate >= :from order by b.id")
    List<Booking> findByContractForUpdate(@Param("contractId") UUID contractId, @Param("statuses") Collection<BookingStatus> statuses,
            @Param("from") LocalDate from);

    /** Names of staff already booked at the same date & time (FN-ADM-CAL-02 conflict check) */
    @Query("""
            select distinct s.fullName from Booking b join b.staff s
            where b.eventDate = :date and b.eventTime = :time and b.status <> :excluded and s.id in :staffIds""")
    List<String> findBusyStaffNames(
            @Param("date") LocalDate date,
            @Param("time") LocalTime time,
            @Param("staffIds") Collection<UUID> staffIds,
            @Param("excluded") BookingStatus excluded);

    /** Has work on this contract already started? (a shoot can happen before the deposit arrives) */
    boolean existsByContractIdAndStatusIn(UUID contractId, Collection<BookingStatus> statuses);

    /** A package used by a booking can only be switched off (FN-ADM-PKG-01) */
    boolean existsByServicePackageId(UUID servicePackageId);

    /** The contract's first appointment, shown as the event date on the public contract page (FN-PUB-CONTR-01) */

    interface StaffBookingCount {
        UUID getStaffId();

        long getTotal();
    }

    @Query("""
            select s.id as staffId, count(b) as total from Booking b join b.staff s
            where b.eventDate between :from and :to and b.status <> :excluded
            group by s.id""")
    List<StaffBookingCount> countPerStaffBetween(
            @Param("from") LocalDate from, @Param("to") LocalDate to, @Param("excluded") BookingStatus excluded);
}
