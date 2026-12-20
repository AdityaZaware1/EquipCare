package com.equipcare.rental.repository;

import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.ReturnStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Database access for rental.return_request. Lists are newest first. */
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, String> {

    List<ReturnRequest> findAllByOrderByCreatedAtDescReturnIdDesc();

    List<ReturnRequest> findByRenterIdOrderByCreatedAtDescReturnIdDesc(String renterId);

    List<ReturnRequest> findByHospitalIdOrderByCreatedAtDescReturnIdDesc(String hospitalId);

    List<ReturnRequest> findByRentalIdInOrderByCreatedAtDescReturnIdDesc(Collection<String> rentalIds);

    List<ReturnRequest> findByAssetIdAndStatus(String assetId, ReturnStatus status);

    long countByRenterIdAndStatusIn(String renterId, Collection<ReturnStatus> statuses);

    long countByHospitalIdAndStatus(String hospitalId, ReturnStatus status);

    /** Loads one return AND locks its row until the transaction ends (no double receipt / completion). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT returnRequest FROM ReturnRequest returnRequest WHERE returnRequest.returnId = :returnId")
    Optional<ReturnRequest> findByIdForUpdate(@Param("returnId") String returnId);

    @Query(value = "SELECT nextval('rental.return_id_seq')", nativeQuery = true)
    long getNextReturnNumber();
}
