package com.equipcare.rental.service;

import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.repository.CatalogItemRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Puts and removes the "hold" on one device: our catalog status AND inventory's asset status change together.
 * Always called inside the caller's @Transactional method: if inventory-service refuses or is down,
 * the exception rolls back our catalog change too.
 */
@Service
public class CatalogHoldService {

    private final CatalogItemRepository catalogItemRepository;
    private final InventoryGateway inventoryGateway;
    private final Clock clock;

    public CatalogHoldService(CatalogItemRepository catalogItemRepository,
                              InventoryGateway inventoryGateway,
                              Clock clock) {
        this.catalogItemRepository = catalogItemRepository;
        this.inventoryGateway = inventoryGateway;
        this.clock = clock;
    }

    /** The item must already be locked by the caller (findByIdForUpdate). AVAILABLE -> RESERVED. */
    public void placeHold(CatalogItem lockedItem, String requestId) {
        lockedItem.setCatalogStatus(CatalogStatus.RESERVED);
        lockedItem.setUpdatedAt(LocalDateTime.now(clock));
        // saveAndFlush: our own database errors happen BEFORE we change anything in inventory-service.
        catalogItemRepository.saveAndFlush(lockedItem);
        inventoryGateway.reserve(lockedItem.getAssetId(), requestId);
    }

    /** RESERVED -> AVAILABLE, and inventory RELEASE (the asset goes back to AVAILABLE if its checks are OK). */
    public void releaseHold(String catalogItemId, String requestId) {
        CatalogItem item = catalogItemRepository.findByIdForUpdate(catalogItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Catalog item", catalogItemId));
        item.setCatalogStatus(CatalogStatus.AVAILABLE);
        item.setUpdatedAt(LocalDateTime.now(clock));
        catalogItemRepository.saveAndFlush(item);
        inventoryGateway.release(item.getAssetId(), requestId);
    }
}
