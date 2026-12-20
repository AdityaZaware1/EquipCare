package com.equipcare.maintenance.repository;

import com.equipcare.maintenance.entity.SanitizationRecord;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Database access for maintenance.sanitization_record (the certificates). Lists are newest first. */
public interface SanitizationRecordRepository extends JpaRepository<SanitizationRecord, String> {

    List<SanitizationRecord> findAllByOrderByPerformedAtDescSanitizationIdDesc();

    /** The newest certificates, as many as the Pageable asks for (dashboard "recent certificates"). */
    List<SanitizationRecord> findAllByOrderByPerformedAtDescSanitizationIdDesc(Pageable pageable);

    long countByPerformedAtGreaterThanEqual(LocalDateTime from);

    @Query(value = "SELECT nextval('maintenance.sanitization_record_id_seq')", nativeQuery = true)
    long getNextRecordNumber();

    @Query(value = "SELECT nextval('maintenance.sanitization_certificate_seq')", nativeQuery = true)
    long getNextCertificateNumber();
}
