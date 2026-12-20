package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.EquipmentRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Database access for inventory.equipment_request.
 */
public interface EquipmentRequestRepository extends JpaRepository<EquipmentRequest, String> {

    /** Newest first. */
    List<EquipmentRequest> findAllByOrderByCreatedAtDescRequestIdDesc();

    List<EquipmentRequest> findByHospitalIdOrderByCreatedAtDescRequestIdDesc(String hospitalId);

    @Query(value = "SELECT nextval('inventory.request_id_seq')", nativeQuery = true)
    long getNextRequestNumber();
}
