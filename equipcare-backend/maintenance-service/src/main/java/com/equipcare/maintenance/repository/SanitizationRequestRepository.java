package com.equipcare.maintenance.repository;

import com.equipcare.maintenance.entity.SanitizationRequest;
import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** Database access for maintenance.sanitization_request. Lists are newest first. */
public interface SanitizationRequestRepository extends JpaRepository<SanitizationRequest, String> {

    List<SanitizationRequest> findAllByOrderByCreatedAtDescRequestIdDesc();

    List<SanitizationRequest> findByStatusOrderByCreatedAtDescRequestIdDesc(SanitizationRequestStatus status);

    List<SanitizationRequest> findByAssetIdAndStatus(String assetId, SanitizationRequestStatus status);

    long countByStatus(SanitizationRequestStatus status);

    @Query(value = "SELECT nextval('maintenance.sanitization_request_id_seq')", nativeQuery = true)
    long getNextRequestNumber();
}
