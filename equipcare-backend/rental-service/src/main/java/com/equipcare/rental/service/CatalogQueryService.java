package com.equipcare.rental.service;

import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.dto.CatalogFilter;
import com.equipcare.rental.dto.CatalogItemResponse;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.repository.CatalogItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Reading the rental catalog: the filtered list and one item.
 *
 * Who sees what:
 *   - External Renter: only published items.
 *   - Hospital Manager: every item of their own hospital + published items of other hospitals.
 *   - Inventory Manager, Group Admin: everything.
 */
@Service
public class CatalogQueryService {

    private final CatalogItemRepository catalogItemRepository;
    private final CatalogResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;

    public CatalogQueryService(CatalogItemRepository catalogItemRepository,
                               CatalogResponseAssembler responseAssembler,
                               RentalAccessGuard accessGuard) {
        this.catalogItemRepository = catalogItemRepository;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
    }

    @Transactional(readOnly = true)
    public List<CatalogItemResponse> listCatalog(CatalogFilter filter) {
        List<CatalogItem> matchingItems = new ArrayList<>();
        for (CatalogItem item : catalogItemRepository.findAllByOrderByCatalogItemIdAsc()) {
            if (canSee(item) && matchesFilter(item, filter)) {
                matchingItems.add(item);
            }
        }

        List<CatalogItemResponse> responses = responseAssembler.toResponses(matchingItems);
        if (!Boolean.TRUE.equals(filter.getBookableOnly())) {
            return responses;
        }
        // "Bookable" needs inventory's readiness, so this filter runs after the responses are built.
        List<CatalogItemResponse> bookableResponses = new ArrayList<>();
        for (CatalogItemResponse response : responses) {
            if (response.isBookable()) {
                bookableResponses.add(response);
            }
        }
        return bookableResponses;
    }

    @Transactional(readOnly = true)
    public CatalogItemResponse getCatalogItem(String catalogItemId) {
        return responseAssembler.toResponse(findVisibleItem(catalogItemId));
    }

    /** The item, or 404 when it does not exist OR the user may not see it (an unpublished item stays hidden). */
    public CatalogItem findVisibleItem(String catalogItemId) {
        CatalogItem item = catalogItemRepository.findById(catalogItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Catalog item", catalogItemId));
        if (!canSee(item)) {
            throw new ResourceNotFoundException("Catalog item", catalogItemId);
        }
        return item;
    }

    private boolean canSee(CatalogItem item) {
        if (item.isPublished()) {
            return true;
        }
        if (accessGuard.isExternalRenter()) {
            return false;
        }
        if (accessGuard.isHospitalManager()) {
            return accessGuard.isOwnHospital(item.getHospitalId());
        }
        return true;
    }

    private boolean matchesFilter(CatalogItem item, CatalogFilter filter) {
        if (filter.getCategory() != null && filter.getCategory() != item.getRentalCategory()) {
            return false;
        }
        String hospitalId = emptyToNull(filter.getHospitalId());
        if (hospitalId != null && !Objects.equals(hospitalId, item.getHospitalId())) {
            return false;
        }
        return matchesSearchText(item, emptyToNull(filter.getSearch()));
    }

    /** Search in the catalog id, asset id, display name, tag and description, ignoring upper/lower case. */
    private boolean matchesSearchText(CatalogItem item, String search) {
        if (search == null) {
            return true;
        }
        String searchText = search.toLowerCase(Locale.ROOT);
        return containsIgnoreCase(item.getCatalogItemId(), searchText)
                || containsIgnoreCase(item.getAssetId(), searchText)
                || containsIgnoreCase(item.getDisplayName(), searchText)
                || containsIgnoreCase(item.getTag(), searchText)
                || containsIgnoreCase(item.getDescription(), searchText);
    }

    private boolean containsIgnoreCase(String value, String lowerCaseSearchText) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerCaseSearchText);
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
