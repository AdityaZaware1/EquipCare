package com.equipcare.org.repository;

import com.equipcare.org.entity.Hospital;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** Database access for org.hospital. */
public interface HospitalRepository extends JpaRepository<Hospital, String> {

    List<Hospital> findAllByOrderByHospitalIdAsc();

    boolean existsByHospitalCode(String hospitalCode);

    /** Is the code used by ANOTHER hospital? (used when editing) */
    boolean existsByHospitalCodeAndHospitalIdNot(String hospitalCode, String hospitalId);

    @Query(value = "SELECT nextval('org.hospital_id_seq')", nativeQuery = true)
    long getNextHospitalNumber();
}
