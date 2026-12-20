package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.CatalogItemResponse;
import com.equipcare.rental.dto.CreateCatalogItemRequest;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.UpdateCatalogItemRequest;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.RentalCategory;
import com.equipcare.rental.repository.CatalogItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A Hospital Manager manages the rental catalog of their own hospital:
 * list a rental-pool asset (new items start UNPUBLISHED), change the rental terms, publish / unpublish.
 *
 * Rate changes never touch existing requests: every request keeps its own snapshot of rate and deposit.
 */
@Service
public class CatalogService {

    private final CatalogItemRepository catalogItemRepository;
    private final CatalogResponseAssembler responseAssembler;
    private final InventoryGateway inventoryGateway;
    private final RentalAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public CatalogService(CatalogItemRepository catalogItemRepository,
                          CatalogResponseAssembler responseAssembler,
                          InventoryGateway inventoryGateway,
                          RentalAccessGuard accessGuard,
                          AuditLogSender auditLogSender,
                          Clock clock) {
        this.catalogItemRepository = catalogItemRepository;
        this.responseAssembler = responseAssembler;
        this.inventoryGateway = inventoryGateway;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    /** RENTAL_POOL assets at the Hospital Manager's hospital that are not in the catalog yet. */
    @Transactional(readOnly = true)
    public List<RentalAssetView> listPublishableAssets() {
        String hospitalId = accessGuard.getOwnHospitalId();
        List<RentalAssetView> publishableAssets = new ArrayList<>();
        for (RentalAssetView asset : inventoryGateway.listRentalPoolAssets(hospitalId)) {
            if (!catalogItemRepository.existsByAssetId(asset.getAssetId())) {
                publishableAssets.add(asset);
            }
        }
        return publishableAssets;
    }

    @Transactional
    public CatalogItemResponse createCatalogItem(CreateCatalogItemRequest request) {
        String assetId = request.getAssetId().trim();
        if (catalogItemRepository.existsByAssetId(assetId)) {
            throw new BusinessException(String.format(RentalConstants.ALREADY_LISTED_MESSAGE, assetId));
        }
        // 400 when the asset is not in the rental pool, 403 when it is at another hospital.
        RentalAssetView asset = inventoryGateway.getRentalPoolAsset(assetId);
        accessGuard.checkOwnHospital(asset.getHospitalId(), RentalConstants.OTHER_HOSPITAL_ASSET_MESSAGE);

        LocalDateTime now = LocalDateTime.now(clock);
        CatalogItem item = new CatalogItem();
        item.setCatalogItemId(String.format(RentalConstants.CATALOG_ITEM_ID_FORMAT,
                catalogItemRepository.getNextCatalogItemNumber()));
        item.setAssetId(assetId);
        item.setHospitalId(asset.getHospitalId());
        item.setCatalogStatus(CatalogStatus.AVAILABLE);
        item.setPublished(false);
        item.setCreatedBy(accessGuard.currentUserId());
        item.setCreatedAt(now);
        applyTerms(item, request.getRentalCategory(), request.getDisplayName(), request.getDailyRate(),
                request.getSecurityDeposit(), request.getMinRentalDays(), request.getDeliveryAvailable(),
                request.getTag(), request.getDescription());
        catalogItemRepository.save(item);

        auditLogSender.sendAudit(AuditAction.CATALOG_ITEM_CREATED, RentalConstants.AUDIT_ENTITY_CATALOG_ITEM,
                item.getCatalogItemId(), item.getHospitalId() + " listed " + assetId + " as " + item.getDisplayName());
        return responseAssembler.toResponse(item);
    }

    @Transactional
    public CatalogItemResponse updateCatalogItem(String catalogItemId, UpdateCatalogItemRequest request) {
        CatalogItem item = findOwnItem(catalogItemId);
        applyTerms(item, request.getRentalCategory(), request.getDisplayName(), request.getDailyRate(),
                request.getSecurityDeposit(), request.getMinRentalDays(), request.getDeliveryAvailable(),
                request.getTag(), request.getDescription());
        catalogItemRepository.save(item);

        auditLogSender.sendAudit(AuditAction.CATALOG_ITEM_UPDATED, RentalConstants.AUDIT_ENTITY_CATALOG_ITEM,
                catalogItemId, "Rental terms of " + catalogItemId + " changed (daily rate " + item.getDailyRate() + ")");
        return responseAssembler.toResponse(item);
    }

    @Transactional
    public CatalogItemResponse publish(String catalogItemId) {
        CatalogItem item = findOwnItem(catalogItemId);
        item.setPublished(true);
        item.setUpdatedAt(LocalDateTime.now(clock));
        catalogItemRepository.save(item);

        auditLogSender.sendAudit(AuditAction.CATALOG_ITEM_PUBLISHED, RentalConstants.AUDIT_ENTITY_CATALOG_ITEM,
                catalogItemId, catalogItemId + " published to renters");
        return responseAssembler.toResponse(item);
    }

    /** Refused while a request holds the device (catalog status is not AVAILABLE). */
    @Transactional
    public CatalogItemResponse unpublish(String catalogItemId) {
        CatalogItem item = findOwnItem(catalogItemId);
        if (item.getCatalogStatus() != CatalogStatus.AVAILABLE) {
            throw new BusinessException(String.format(RentalConstants.UNPUBLISH_NOT_AVAILABLE_MESSAGE,
                    item.getCatalogStatus()));
        }
        item.setPublished(false);
        item.setUpdatedAt(LocalDateTime.now(clock));
        catalogItemRepository.save(item);

        auditLogSender.sendAudit(AuditAction.CATALOG_ITEM_UNPUBLISHED, RentalConstants.AUDIT_ENTITY_CATALOG_ITEM,
                catalogItemId, catalogItemId + " hidden from renters");
        return responseAssembler.toResponse(item);
    }

    /** 404 when it does not exist, 403 when it belongs to another hospital. */
    private CatalogItem findOwnItem(String catalogItemId) {
        CatalogItem item = catalogItemRepository.findById(catalogItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Catalog item", catalogItemId));
        accessGuard.checkOwnHospital(item.getHospitalId(), RentalConstants.OTHER_HOSPITAL_ITEM_MESSAGE);
        return item;
    }

    /** The rental terms, the same for "create" and "update". */
    private void applyTerms(CatalogItem item, RentalCategory rentalCategory, String displayName,
                            BigDecimal dailyRate, BigDecimal securityDeposit, Integer minRentalDays,
                            Boolean deliveryAvailable, String tag, String description) {
        item.setRentalCategory(rentalCategory);
        item.setDisplayName(displayName.trim());
        item.setDailyRate(dailyRate);
        item.setSecurityDeposit(securityDeposit);
        item.setMinRentalDays(minRentalDays);
        item.setDeliveryAvailable(!Boolean.FALSE.equals(deliveryAvailable));
        item.setTag(emptyToNull(tag));
        item.setDescription(emptyToNull(description));
        item.setUpdatedAt(LocalDateTime.now(clock));
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
