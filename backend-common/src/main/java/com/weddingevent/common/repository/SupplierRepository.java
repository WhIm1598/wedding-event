package com.weddingevent.common.repository;

import com.weddingevent.common.domain.Supplier;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    @EntityGraph(attributePaths = "prices")
    List<Supplier> findAllByOrderByNameAsc();
}
