package com.weddingevent.common.repository;

import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.enums.ContractStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContractRepository extends JpaRepository<Contract, UUID> {

    @EntityGraph(attributePaths = "items")
    List<Contract> findAllByOrderByContractDateDescCreatedAtDesc();

    long countByStatusIn(Collection<ContractStatus> statuses);

    long countByContractDateBetween(LocalDate from, LocalDate to);

    boolean existsByLeadIdAndStatusNot(UUID leadId, ContractStatus status);

    record LeadEventDate(UUID leadId, LocalDate eventDate) {}

    /** Per customer: their next wedding date from {@code today} on, else the latest past one; cancelled contracts don't count */
    @Query("""
            select new com.weddingevent.common.repository.ContractRepository$LeadEventDate(c.lead.id,
                coalesce(min(case when c.eventDate >= :today then c.eventDate end), max(c.eventDate)))
            from Contract c
            where c.lead.id in :leadIds and c.eventDate is not null
              and c.status <> com.weddingevent.common.domain.enums.ContractStatus.CANCELLED
            group by c.lead.id""")
    List<LeadEventDate> findEventDates(@Param("leadIds") Collection<UUID> leadIds, @Param("today") LocalDate today);

    /** A package used by a contract can only be switched off (FN-ADM-PKG-01) */
    @Query("select count(c) > 0 from Contract c join c.items i where i.servicePackage.id = :servicePackageId")
    boolean existsByServicePackageId(@Param("servicePackageId") UUID servicePackageId);

    Optional<Contract> findByPublicTokenHash(String publicTokenHash);

    /** Does the customer have a contract in one of these states? */
    boolean existsByLeadIdAndStatusIn(UUID leadId, Collection<ContractStatus> statuses);

    /** Case-insensitive search on customer, phone or contract number; {@code pattern} lower-case with % */
    @Query("""
            select c from Contract c
            where lower(c.customerName) like :pattern or c.phone like :pattern or lower(c.contractNumber) like :pattern
            order by c.contractDate desc""")
    List<Contract> search(@Param("pattern") String pattern, Limit limit);
}
