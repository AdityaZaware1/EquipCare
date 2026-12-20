package com.equipcare.logistics.repository;

import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Database access for logistics.logistics_job. Lists are newest first. */
public interface LogisticsJobRepository extends JpaRepository<LogisticsJob, String> {

    List<LogisticsJob> findAllByOrderByCreatedAtDescJobIdDesc();

    List<LogisticsJob> findByRentalIdOrderByCreatedAtAscJobIdAsc(String rentalId);

    List<LogisticsJob> findByRentalIdAndJobTypeAndStatusNot(String rentalId, JobType jobType, JobStatus status);

    long countByStatus(JobStatus status);

    /** Loads one job AND locks its row until the transaction ends (no double assignment). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT job FROM LogisticsJob job WHERE job.jobId = :jobId")
    Optional<LogisticsJob> findByIdForUpdate(@Param("jobId") String jobId);

    @Query(value = "SELECT nextval('logistics.job_id_seq')", nativeQuery = true)
    long getNextJobNumber();
}
