package com.weddingevent.common.repository;

import com.weddingevent.common.domain.LeadActivity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeadActivityRepository extends JpaRepository<LeadActivity, UUID> {

    @EntityGraph(attributePaths = "actor")
    List<LeadActivity> findByLeadIdOrderBySeqDesc(UUID leadId);
}
