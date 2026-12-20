package com.equipcare.maintenance.repository;

import com.equipcare.maintenance.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Database access for maintenance.maintenance_record. Lists are newest first. */
public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, String> {

    List<MaintenanceRecord> findAllByOrderByPerformedAtDescMaintenanceIdDesc();

    List<MaintenanceRecord> findByAssetIdOrderByPerformedAtDescMaintenanceIdDesc(String assetId);


    long countByPerformedAtGreaterThanEqual(LocalDateTime from);

    @Query(value = "SELECT nextval('maintenance.maintenance_id_seq')", nativeQuery = true)
    long getNextMaintenanceNumber();
}
