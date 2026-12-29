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

    /** With each customer's assignee (CR-32), so the list makes no query per contract */
    @EntityGraph(attributePaths = {"items", "lead.assignee"})
    List<Contract> findAllByOrderByContractDateDescCreatedAtDesc();

    long countByStatusIn(Collection<ContractStatus> statuses);

    long countByContractDateBetween(LocalDate from, LocalDate to);

    boolean existsByLeadIdAndStatusNot(UUID leadId, ContractStatus status);

    /** CR-25: the contracts of these customers, newest first */
    List<Contract> findByLeadIdInOrderByCreatedAtDesc(Collection<UUID> leadIds);

    /** A package used by a contract can only be switched off (FN-ADM-PKG-01) */
    @Query("select count(c) > 0 from Contract c join c.items i where i.servicePackage.id = :servicePackageId")
    boolean existsByServicePackageId(@Param("servicePackageId") UUID servicePackageId);

    Optional<Contract> findByPublicTokenHash(String publicTokenHash);

    /** CR-30: the customer's newest contract in one of these states */
    Optional<Contract> findFirstByLeadIdAndStatusInOrderByCreatedAtDesc(UUID leadId, Collection<ContractStatus> statuses);

    /** Does the customer have a contract in one of these states? */
    boolean existsByLeadIdAndStatusIn(UUID leadId, Collection<ContractStatus> statuses);

    /** Case-insensitive search on customer, phone or contract number; {@code pattern} lower-case with % */
    @Query("""
            select c from Contract c
            where lower(c.customerName) like :pattern or c.phone like :pattern or lower(c.contractNumber) like :pattern
            order by c.contractDate desc""")
    List<Contract> search(@Param("pattern") String pattern, Limit limit);
}
