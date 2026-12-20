package com.equipcare.rental.service;

import com.equipcare.rental.dto.RecallResponse;
import com.equipcare.rental.dto.ReturnResponse;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.Recall;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.mapper.RentalOperationsMapper;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.ReturnRequestRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds return and recall responses for a whole list with few queries: the rentals, catalog items and
 * returns are loaded in one query each (no other service is called).
 */
@Component
public class ReturnResponseAssembler {

    private final RentalRepository rentalRepository;
    private final CatalogItemRepository catalogItemRepository;
    private final ReturnRequestRepository returnRepository;

    public ReturnResponseAssembler(RentalRepository rentalRepository,
                                   CatalogItemRepository catalogItemRepository,
                                   ReturnRequestRepository returnRepository) {
        this.rentalRepository = rentalRepository;
        this.catalogItemRepository = catalogItemRepository;
        this.returnRepository = returnRepository;
    }

    public List<ReturnResponse> toReturnResponses(List<ReturnRequest> returns) {
        Set<String> rentalIds = new HashSet<>();
        for (ReturnRequest returnRequest : returns) {
            rentalIds.add(returnRequest.getRentalId());
        }
        Map<String, Rental> rentalsById = loadRentals(rentalIds);
        Map<String, String> displayNames = loadDisplayNames(rentalsById);

        List<ReturnResponse> responses = new ArrayList<>();
        for (ReturnRequest returnRequest : returns) {
            Rental rental = rentalsById.get(returnRequest.getRentalId());
            responses.add(RentalOperationsMapper.toReturnResponse(returnRequest, rental, displayNameOf(rental, displayNames)));
        }
        return responses;
    }

    public ReturnResponse toReturnResponse(ReturnRequest returnRequest) {
        return toReturnResponses(List.of(returnRequest)).get(0);
    }

    public List<RecallResponse> toRecallResponses(List<Recall> recalls) {
        Set<String> rentalIds = new HashSet<>();
        Set<String> returnIds = new HashSet<>();
        for (Recall recall : recalls) {
            rentalIds.add(recall.getRentalId());
            returnIds.add(recall.getReturnId());
        }
        Map<String, Rental> rentalsById = loadRentals(rentalIds);
        Map<String, String> displayNames = loadDisplayNames(rentalsById);
        Map<String, ReturnStatus> returnStatuses = new HashMap<>();
        for (ReturnRequest returnRequest : returnRepository.findAllById(returnIds)) {
            returnStatuses.put(returnRequest.getReturnId(), returnRequest.getStatus());
        }

        List<RecallResponse> responses = new ArrayList<>();
        for (Recall recall : recalls) {
            Rental rental = rentalsById.get(recall.getRentalId());
            responses.add(RentalOperationsMapper.toRecallResponse(recall, rental, displayNameOf(rental, displayNames),
                    returnStatuses.get(recall.getReturnId())));
        }
        return responses;
    }

    public RecallResponse toRecallResponse(Recall recall) {
        return toRecallResponses(List.of(recall)).get(0);
    }

    private Map<String, Rental> loadRentals(Set<String> rentalIds) {
        Map<String, Rental> rentalsById = new HashMap<>();
        if (rentalIds.isEmpty()) {
            return rentalsById;
        }
        for (Rental rental : rentalRepository.findAllById(rentalIds)) {
            rentalsById.put(rental.getRentalId(), rental);
        }
        return rentalsById;
    }

    /** Display names by catalog item id. */
    private Map<String, String> loadDisplayNames(Map<String, Rental> rentalsById) {
        Set<String> catalogItemIds = new HashSet<>();
        for (Rental rental : rentalsById.values()) {
            catalogItemIds.add(rental.getCatalogItemId());
        }
        Map<String, String> displayNames = new HashMap<>();
        if (catalogItemIds.isEmpty()) {
            return displayNames;
        }
        for (CatalogItem item : catalogItemRepository.findAllById(catalogItemIds)) {
            displayNames.put(item.getCatalogItemId(), item.getDisplayName());
        }
        return displayNames;
    }

    private String displayNameOf(Rental rental, Map<String, String> displayNames) {
        if (rental == null) {
            return null;
        }
        return displayNames.get(rental.getCatalogItemId());
    }
}
