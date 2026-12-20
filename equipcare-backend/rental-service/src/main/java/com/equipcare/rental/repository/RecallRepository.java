package com.equipcare.rental.repository;

import com.equipcare.rental.entity.Recall;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** Database access for rental.recall. Lists are newest first. */
public interface RecallRepository extends JpaRepository<Recall, String> {

    List<Recall> findAllByOrderByRecalledAtDescRecallIdDesc();

    List<Recall> findByHospitalIdOrderByRecalledAtDescRecallIdDesc(String hospitalId);

    @Query(value = "SELECT nextval('rental.recall_id_seq')", nativeQuery = true)
    long getNextRecallNumber();
}
