package com.equipcare.rental.service;

import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.RentalResponse;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.repository.RentalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Reading rentals (read-only in Phase 5): renters see their own, Hospital Managers their hospital's,
 * Inventory Manager, Group Admin and Logistics all of them.
 */
@Service
public class RentalQueryService {

    private final RentalRepository rentalRepository;
    private final RentalResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;

    public RentalQueryService(RentalRepository rentalRepository,
                              RentalResponseAssembler responseAssembler,
                              RentalAccessGuard accessGuard) {
        this.rentalRepository = rentalRepository;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
    }

    @Transactional(readOnly = true)
    public List<RentalResponse> listRentals(RentalStatus status) {
        List<Rental> matchingRentals = new ArrayList<>();
        for (Rental rental : loadVisibleRentals()) {
            if (status == null || rental.getStatus() == status) {
                matchingRentals.add(rental);
            }
        }
        return responseAssembler.toRentalResponses(matchingRentals);
    }

    @Transactional(readOnly = true)
    public RentalResponse getRental(String rentalId) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental", rentalId));
        if (!accessGuard.canSee(rental.getRenterId(), rental.getHospitalId())) {
            throw new ForbiddenException(forbiddenMessage());
        }
        return responseAssembler.toRentalResponse(rental);
    }

    private List<Rental> loadVisibleRentals() {
        if (accessGuard.isExternalRenter()) {
            return rentalRepository.findByRenterIdOrderByCreatedAtDescRentalIdDesc(accessGuard.currentUserId());
        }
        if (accessGuard.isHospitalManager()) {
            return rentalRepository.findByHospitalIdOrderByCreatedAtDescRentalIdDesc(accessGuard.getOwnHospitalId());
        }
        return rentalRepository.findAllByOrderByCreatedAtDescRentalIdDesc();
    }

    private String forbiddenMessage() {
        if (accessGuard.isExternalRenter()) {
            return RentalConstants.NOT_OWN_RENTAL_MESSAGE;
        }
        return RentalConstants.OTHER_HOSPITAL_RENTAL_MESSAGE;
    }
}
