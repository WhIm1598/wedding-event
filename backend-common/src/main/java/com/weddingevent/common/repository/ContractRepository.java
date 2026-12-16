package com.weddingevent.common.repository;

import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.enums.ContractStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContractRepository extends JpaRepository<Contract, UUID> {

    List<Contract> findAllByOrderByContractDateDescCreatedAtDesc();

    long countByStatusIn(Collection<ContractStatus> statuses);

    long countByContractDateBetween(LocalDate from, LocalDate to);

    boolean existsByLeadId(UUID leadId);

    /** A package used by a contract can only be switched off (FN-ADM-PKG-01) */
    boolean existsByServicePackageId(UUID servicePackageId);

    Optional<Contract> findByPublicTokenHash(String publicTokenHash);

    /** Does the customer still have an effective contract in these states? Drafts aren't effective (GLOSSARY). */
    boolean existsByLeadIdAndStatusIn(UUID leadId, Collection<ContractStatus> statuses);

    /** Case-insensitive search on customer, phone or contract number; {@code pattern} lower-case with % */
    @Query("""
            select c from Contract c
            where lower(c.customerName) like :pattern or c.phone like :pattern or lower(c.contractNumber) like :pattern
            order by c.contractDate desc""")
    List<Contract> search(@Param("pattern") String pattern, Limit limit);
}
