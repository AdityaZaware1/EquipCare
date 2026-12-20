package com.equipcare.rental.service;

import com.equipcare.rental.dto.CatalogItemResponse;
import com.equipcare.rental.dto.HospitalSummary;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.entity.CartItem;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.mapper.CatalogMapper;
import com.equipcare.rental.repository.CartItemRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns catalog items into CatalogItemResponse objects.
 *
 * For a whole list it asks inventory-service ONCE (all rental-pool assets) and org-service ONCE (all hospitals),
 * never once per item. If inventory-service is down, every item is shown with bookable=false and the reason
 * "Readiness check unavailable" (the page still opens).
 */
@Component
public class CatalogResponseAssembler {

    private final InventoryGateway inventoryGateway;
    private final OrgLookupService orgLookupService;
    private final BookabilityChecker bookabilityChecker;
    private final CartItemRepository cartItemRepository;
    private final RentalAccessGuard accessGuard;

    public CatalogResponseAssembler(InventoryGateway inventoryGateway,
                                    OrgLookupService orgLookupService,
                                    BookabilityChecker bookabilityChecker,
                                    CartItemRepository cartItemRepository,
                                    RentalAccessGuard accessGuard) {
        this.inventoryGateway = inventoryGateway;
        this.orgLookupService = orgLookupService;
        this.bookabilityChecker = bookabilityChecker;
        this.cartItemRepository = cartItemRepository;
        this.accessGuard = accessGuard;
    }

    public List<CatalogItemResponse> toResponses(List<CatalogItem> items) {
        Map<String, RentalAssetView> assetsById = inventoryGateway.getRentalPoolByAssetIdOrNull();
        Map<String, HospitalSummary> hospitalsById = orgLookupService.getHospitalsByIdOrEmpty();
        Set<String> cartItemIds = loadMyCartItemIds();

        List<CatalogItemResponse> responses = new ArrayList<>();
        for (CatalogItem item : items) {
            responses.add(toResponse(item, assetsById, hospitalsById, cartItemIds));
        }
        return responses;
    }

    public CatalogItemResponse toResponse(CatalogItem item) {
        return toResponses(List.of(item)).get(0);
    }

    /** @param assetsById null = inventory-service could not be reached */
    private CatalogItemResponse toResponse(CatalogItem item,
                                           Map<String, RentalAssetView> assetsById,
                                           Map<String, HospitalSummary> hospitalsById,
                                           Set<String> cartItemIds) {
        boolean inventoryOnline = assetsById != null;
        RentalAssetView asset = null;
        if (inventoryOnline) {
            asset = assetsById.get(item.getAssetId());
        }
        List<String> reasons = bookabilityChecker.findNotBookableReasons(item, asset, inventoryOnline);
        HospitalSummary hospital = hospitalsById.get(item.getHospitalId());
        boolean inCart = cartItemIds.contains(item.getCatalogItemId());
        return CatalogMapper.toResponse(item, asset, hospital, reasons, inCart);
    }

    /** Only renters have a cart; for everyone else the set is empty. */
    private Set<String> loadMyCartItemIds() {
        Set<String> cartItemIds = new HashSet<>();
        if (!accessGuard.isExternalRenter()) {
            return cartItemIds;
        }
        for (CartItem cartItem : cartItemRepository.findByUserIdOrderByAddedAtAscCartItemIdAsc(accessGuard.currentUserId())) {
            cartItemIds.add(cartItem.getCatalogItemId());
        }
        return cartItemIds;
    }
}
