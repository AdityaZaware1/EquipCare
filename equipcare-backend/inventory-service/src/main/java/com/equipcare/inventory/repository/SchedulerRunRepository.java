package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.SchedulerRun;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Database access for inventory.scheduler_run. Lists are newest first. */
public interface SchedulerRunRepository extends JpaRepository<SchedulerRun, String> {

    /** The newest runs; the Pageable says how many. */
    List<SchedulerRun> findAllByOrderByStartedAtDescRunIdDesc(Pageable pageable);

    /** The last run of one job (for the "last run" column of the admin dashboard). */
    Optional<SchedulerRun> findFirstByJobNameOrderByStartedAtDescRunIdDesc(String jobName);

    @Query(value = "SELECT nextval('inventory.scheduler_run_id_seq')", nativeQuery = true)
    long getNextRunNumber();
}
