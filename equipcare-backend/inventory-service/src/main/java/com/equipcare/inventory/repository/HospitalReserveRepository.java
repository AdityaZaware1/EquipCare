package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.HospitalReserve;
import com.equipcare.inventory.enums.RecordStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Database access for inventory.hospital_reserve.
 */
public interface HospitalReserveRepository extends JpaRepository<HospitalReserve, String> {

    List<HospitalReserve> findAllByOrderByReserveIdAsc();

    List<HospitalReserve> findByHospitalIdOrderByReserveIdAsc(String hospitalId);

    List<HospitalReserve> findByStatusOrderByReserveIdAsc(RecordStatus status);

    List<HospitalReserve> findByHospitalIdAndStatusOrderByReserveIdAsc(String hospitalId, RecordStatus status);

    @Query(value = "SELECT nextval('inventory.reserve_id_seq')", nativeQuery = true)
    long getNextReserveNumber();
}
