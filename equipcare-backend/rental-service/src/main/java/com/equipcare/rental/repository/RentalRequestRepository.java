package com.equipcare.rental.repository;

import com.equipcare.rental.entity.RentalRequest;
import com.equipcare.rental.enums.RentalRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Database access for rental.rental_request. Lists are newest first. */
public interface RentalRequestRepository extends JpaRepository<RentalRequest, String> {

    List<RentalRequest> findAllByOrderByCreatedAtDescRequestIdDesc();

    List<RentalRequest> findByRenterIdOrderByCreatedAtDescRequestIdDesc(String renterId);

    List<RentalRequest> findByHospitalIdOrderByCreatedAtDescRequestIdDesc(String hospitalId);

    /**
     * Loads one request AND locks its row until the transaction ends, so a cancel and a decision
     * on the same request can never both succeed (the second one waits, then sees it is no longer PENDING).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT request FROM RentalRequest request WHERE request.requestId = :requestId")
    Optional<RentalRequest> findByIdForUpdate(@Param("requestId") String requestId);

    long countByRenterIdAndStatus(String renterId, RentalRequestStatus status);

    long countByHospitalIdAndStatus(String hospitalId, RentalRequestStatus status);

    @Query(value = "SELECT nextval('rental.rental_request_id_seq')", nativeQuery = true)
    long getNextRequestNumber();

    @Query(value = "SELECT nextval('rental.contract_no_seq')", nativeQuery = true)
    long getNextContractNumber();
}
