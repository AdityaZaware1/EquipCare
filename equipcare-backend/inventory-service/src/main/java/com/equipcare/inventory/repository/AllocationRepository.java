package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.Allocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Database access for inventory.allocation (and its allocation_item rows).
 */
public interface AllocationRepository extends JpaRepository<Allocation, String> {

    /** Newest first. */
    List<Allocation> findAllByOrderByCreatedAtDescAllocationIdDesc();

    List<Allocation> findByRequestIdOrderByAllocationIdAsc(String requestId);

    @Query(value = "SELECT nextval('inventory.allocation_id_seq')", nativeQuery = true)
    long getNextAllocationNumber();
}
