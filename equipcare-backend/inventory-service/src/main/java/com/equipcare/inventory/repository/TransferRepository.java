package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * Database access for inventory.transfer.
 */
public interface TransferRepository extends JpaRepository<Transfer, String> {

    /** Newest first. */
    List<Transfer> findAllByOrderByCreatedAtDescTransferIdDesc();

    List<Transfer> findByDestinationHospitalIdOrderByCreatedAtDescTransferIdDesc(String destinationHospitalId);

    /** Most recently changed first (for the logistics dashboard). */
    List<Transfer> findAllByOrderByUpdatedAtDescTransferIdDesc();

    Optional<Transfer> findByAllocationAllocationId(String allocationId);

    @Query(value = "SELECT nextval('inventory.transfer_id_seq')", nativeQuery = true)
    long getNextTransferNumber();
}
