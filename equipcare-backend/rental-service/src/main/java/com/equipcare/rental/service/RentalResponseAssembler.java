package com.equipcare.rental.service;

import com.equipcare.rental.dto.HospitalSummary;
import com.equipcare.rental.dto.RentalRequestResponse;
import com.equipcare.rental.dto.RentalResponse;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.RentalExtension;
import com.equipcare.rental.entity.RentalRequest;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.ExtensionStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.mapper.RentalOperationsMapper;
import com.equipcare.rental.mapper.RentalRequestMapper;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalExtensionRepository;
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
 * Builds request and rental responses for a whole list with few calls: the catalog items, rentals,
 * extensions and returns come from our own database in one query each, the hospital names from org-service
 * in one call. inventory-service is NOT needed here, so these lists work even when it is down.
 *
 * Phase 6: each rental also gets its extension summary, its open return and the can* flags
 * (what the CURRENT user may do with it: extend / return = its renter, recall = its Hospital Manager).
 */
@Component
public class RentalResponseAssembler {

    private final CatalogItemRepository catalogItemRepository;
    private final RentalRepository rentalRepository;
    private final OrgLookupService orgLookupService;
    private final RentalExtensionRepository extensionRepository;
    private final ReturnRequestRepository returnRepository;
    private final RentalAccessGuard accessGuard;

    public RentalResponseAssembler(CatalogItemRepository catalogItemRepository,
                                   RentalRepository rentalRepository,
                                   OrgLookupService orgLookupService,
                                   RentalExtensionRepository extensionRepository,
                                   ReturnRequestRepository returnRepository,
                                   RentalAccessGuard accessGuard) {
        this.catalogItemRepository = catalogItemRepository;
        this.rentalRepository = rentalRepository;
        this.orgLookupService = orgLookupService;
        this.extensionRepository = extensionRepository;
        this.returnRepository = returnRepository;
        this.accessGuard = accessGuard;
    }

    public List<RentalRequestResponse> toRequestResponses(List<RentalRequest> requests) {
        Set<String> catalogItemIds = new HashSet<>();
        Set<String> requestIds = new HashSet<>();
        for (RentalRequest request : requests) {
            catalogItemIds.add(request.getCatalogItemId());
            requestIds.add(request.getRequestId());
        }
        Map<String, String> displayNames = loadDisplayNames(catalogItemIds);
        Map<String, HospitalSummary> hospitalsById = orgLookupService.getHospitalsByIdOrEmpty();
        Map<String, String> rentalIdsByRequestId = new HashMap<>();
        if (!requestIds.isEmpty()) {
            for (Rental rental : rentalRepository.findByRequestIdIn(requestIds)) {
                rentalIdsByRequestId.put(rental.getRequestId(), rental.getRentalId());
            }
        }

        List<RentalRequestResponse> responses = new ArrayList<>();
        for (RentalRequest request : requests) {
            responses.add(RentalRequestMapper.toRequestResponse(request,
                    displayNames.get(request.getCatalogItemId()),
                    hospitalName(hospitalsById, request.getHospitalId()),
                    rentalIdsByRequestId.get(request.getRequestId())));
        }
        return responses;
    }

    public RentalRequestResponse toRequestResponse(RentalRequest request) {
        return toRequestResponses(List.of(request)).get(0);
    }

    public List<RentalResponse> toRentalResponses(List<Rental> rentals) {
        Set<String> catalogItemIds = new HashSet<>();
        Set<String> rentalIds = new HashSet<>();
        for (Rental rental : rentals) {
            catalogItemIds.add(rental.getCatalogItemId());
            rentalIds.add(rental.getRentalId());
        }
        Map<String, String> displayNames = loadDisplayNames(catalogItemIds);
        Map<String, HospitalSummary> hospitalsById = orgLookupService.getHospitalsByIdOrEmpty();
        Map<String, List<RentalExtension>> extensionsByRental = loadExtensions(rentalIds);
        Map<String, ReturnRequest> openReturnsByRental = loadOpenReturns(rentalIds);

        List<RentalResponse> responses = new ArrayList<>();
        for (Rental rental : rentals) {
            String displayName = displayNames.get(rental.getCatalogItemId());
            RentalResponse response = RentalRequestMapper.toRentalResponse(rental, displayName,
                    hospitalName(hospitalsById, rental.getHospitalId()));
            List<RentalExtension> extensions = extensionsByRental.getOrDefault(rental.getRentalId(), List.of());
            response.setExtensionCount(extensions.size());
            if (!extensions.isEmpty()) {
                response.setLatestExtension(RentalOperationsMapper.toExtensionResponse(extensions.get(0)));
            }
            ReturnRequest openReturn = openReturnsByRental.get(rental.getRentalId());
            if (openReturn != null) {
                response.setActiveReturn(RentalOperationsMapper.toReturnResponse(openReturn, rental, displayName));
            }
            setActionFlags(response, rental, extensions);
            responses.add(response);
        }
        return responses;
    }

    /** Extensions per rental, newest first (one query for the whole list). */
    private Map<String, List<RentalExtension>> loadExtensions(Set<String> rentalIds) {
        Map<String, List<RentalExtension>> extensionsByRental = new HashMap<>();
        if (rentalIds.isEmpty()) {
            return extensionsByRental;
        }
        for (RentalExtension extension : extensionRepository.findByRentalIdInOrderByCreatedAtDescExtensionIdDesc(rentalIds)) {
            extensionsByRental.computeIfAbsent(extension.getRentalId(), key -> new ArrayList<>()).add(extension);
        }
        return extensionsByRental;
    }

    /** The newest return per rental that is not RETURNED yet (one query for the whole list). */
    private Map<String, ReturnRequest> loadOpenReturns(Set<String> rentalIds) {
        Map<String, ReturnRequest> openReturnsByRental = new HashMap<>();
        if (rentalIds.isEmpty()) {
            return openReturnsByRental;
        }
        for (ReturnRequest returnRequest : returnRepository.findByRentalIdInOrderByCreatedAtDescReturnIdDesc(rentalIds)) {
            boolean open = returnRequest.getStatus() != ReturnStatus.RETURNED;
            if (open && !openReturnsByRental.containsKey(returnRequest.getRentalId())) {
                openReturnsByRental.put(returnRequest.getRentalId(), returnRequest);
            }
        }
        return openReturnsByRental;
    }

    /** What the current user may do: extend / return (its renter, ACTIVE), recall (its Hospital Manager, ACTIVE). */
    private void setActionFlags(RentalResponse response, Rental rental, List<RentalExtension> extensions) {
        boolean active = rental.getStatus() == RentalStatus.ACTIVE;
        boolean ownRenter = accessGuard.isOwnRenter(rental.getRenterId());
        boolean hasPendingExtension = false;
        for (RentalExtension extension : extensions) {
            if (extension.getStatus() == ExtensionStatus.PENDING) {
                hasPendingExtension = true;
            }
        }
        response.setCanExtend(active && ownRenter && !hasPendingExtension);
        response.setCanReturn(active && ownRenter);
        response.setCanRecall(active && accessGuard.isHospitalManagerOf(rental.getHospitalId()));
    }

    public RentalResponse toRentalResponse(Rental rental) {
        return toRentalResponses(List.of(rental)).get(0);
    }

    private Map<String, String> loadDisplayNames(Set<String> catalogItemIds) {
        Map<String, String> displayNames = new HashMap<>();
        if (catalogItemIds.isEmpty()) {
            return displayNames;
        }
        for (CatalogItem item : catalogItemRepository.findAllById(catalogItemIds)) {
            displayNames.put(item.getCatalogItemId(), item.getDisplayName());
        }
        return displayNames;
    }

    private String hospitalName(Map<String, HospitalSummary> hospitalsById, String hospitalId) {
        HospitalSummary hospital = hospitalsById.get(hospitalId);
        if (hospital == null) {
            return null;
        }
        return hospital.getHospitalName();
    }
}
