package com.equipcare.rental.service;

import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.RentalRequestResponse;
import com.equipcare.rental.entity.RentalRequest;
import com.equipcare.rental.enums.RentalRequestStatus;
import com.equipcare.rental.repository.RentalRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Reading rental requests (newest first): renters see their own, Hospital Managers their hospital's,
 * Inventory Manager and Group Admin all of them.
 */
@Service
public class RentalRequestQueryService {

    private final RentalRequestRepository requestRepository;
    private final RentalResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;

    public RentalRequestQueryService(RentalRequestRepository requestRepository,
                                     RentalResponseAssembler responseAssembler,
                                     RentalAccessGuard accessGuard) {
        this.requestRepository = requestRepository;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
    }

    @Transactional(readOnly = true)
    public List<RentalRequestResponse> listRequests(RentalRequestStatus status) {
        List<RentalRequest> matchingRequests = new ArrayList<>();
        for (RentalRequest request : loadVisibleRequests()) {
            if (status == null || request.getStatus() == status) {
                matchingRequests.add(request);
            }
        }
        return responseAssembler.toRequestResponses(matchingRequests);
    }

    @Transactional(readOnly = true)
    public RentalRequestResponse getRequest(String requestId) {
        RentalRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental request", requestId));
        if (!accessGuard.canSee(request.getRenterId(), request.getHospitalId())) {
            throw new ForbiddenException(forbiddenMessage());
        }
        return responseAssembler.toRequestResponse(request);
    }

    /** The database query already limits the rows to what the user may see. */
    private List<RentalRequest> loadVisibleRequests() {
        if (accessGuard.isExternalRenter()) {
            return requestRepository.findByRenterIdOrderByCreatedAtDescRequestIdDesc(accessGuard.currentUserId());
        }
        if (accessGuard.isHospitalManager()) {
            return requestRepository.findByHospitalIdOrderByCreatedAtDescRequestIdDesc(accessGuard.getOwnHospitalId());
        }
        return requestRepository.findAllByOrderByCreatedAtDescRequestIdDesc();
    }

    private String forbiddenMessage() {
        if (accessGuard.isExternalRenter()) {
            return RentalConstants.NOT_OWN_REQUEST_MESSAGE;
        }
        return RentalConstants.OTHER_HOSPITAL_REQUEST_MESSAGE;
    }
}
