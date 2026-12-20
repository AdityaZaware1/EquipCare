package com.equipcare.maintenance.repository;

import com.equipcare.maintenance.entity.InspectionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Database access for maintenance.inspection_record. Lists are newest first. */
public interface InspectionRecordRepository extends JpaRepository<InspectionRecord, String> {

    List<InspectionRecord> findAllByOrderByPerformedAtDescInspectionIdDesc();

    List<InspectionRecord> findByAssetIdOrderByPerformedAtDescInspectionIdDesc(String assetId);


    long countByPerformedAtGreaterThanEqual(LocalDateTime from);

    @Query(value = "SELECT nextval('maintenance.inspection_id_seq')", nativeQuery = true)
    long getNextInspectionNumber();
}
