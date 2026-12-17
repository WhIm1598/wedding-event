package com.weddingevent.common.repository;

import com.weddingevent.common.domain.ContractEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractEventRepository extends JpaRepository<ContractEvent, UUID> {

    @EntityGraph(attributePaths = "actor")
    List<ContractEvent> findByContractIdOrderBySeqDesc(UUID contractId);
}
