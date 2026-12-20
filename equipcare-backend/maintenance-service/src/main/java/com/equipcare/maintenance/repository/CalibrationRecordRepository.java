package com.equipcare.maintenance.repository;

import com.equipcare.maintenance.entity.CalibrationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Database access for maintenance.calibration_record. Lists are newest first. */
public interface CalibrationRecordRepository extends JpaRepository<CalibrationRecord, String> {

    List<CalibrationRecord> findAllByOrderByPerformedAtDescCalibrationIdDesc();

    List<CalibrationRecord> findByAssetIdOrderByPerformedAtDescCalibrationIdDesc(String assetId);


    /** Certificate numbers are unique, ignoring upper/lower case. */
    boolean existsByCertificateNoIgnoreCase(String certificateNo);

    long countByPerformedAtGreaterThanEqual(LocalDateTime from);

    @Query(value = "SELECT nextval('maintenance.calibration_id_seq')", nativeQuery = true)
    long getNextCalibrationNumber();
}
