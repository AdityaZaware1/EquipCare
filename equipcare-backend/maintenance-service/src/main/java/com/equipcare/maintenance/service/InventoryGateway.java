package com.equipcare.maintenance.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.exception.ServiceUnavailableException;
import com.equipcare.maintenance.client.InventoryServiceClient;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.ExpenseRequest;
import com.equipcare.maintenance.dto.ReadinessSummary;
import com.equipcare.maintenance.dto.ReadinessUpdateRequest;
import com.equipcare.maintenance.dto.RentalPoolAssetSummary;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Every call to inventory-service goes through here, so failures always become the same clear errors:
 *   inventory 404 -> 404, 403 -> 403, 400 -> 400 with inventory's message,
 *   anything else (service down, timeout, 5xx) -> 503.
 *
 * Because the callers run inside a @Transactional method, any of these errors also ROLLS BACK
 * the maintenance record (contract: never save a record the asset does not reflect).
 */
@Service
public class InventoryGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(InventoryGateway.class);
    private static final String MESSAGE_FIELD = "message";

    private final InventoryServiceClient inventoryServiceClient;
    private final ObjectMapper objectMapper;

    public InventoryGateway(InventoryServiceClient inventoryServiceClient, ObjectMapper objectMapper) {
        this.inventoryServiceClient = inventoryServiceClient;
        this.objectMapper = objectMapper;
    }

    public AssetSummary getAsset(String assetId) {
        try {
            return inventoryServiceClient.getAsset(assetId);
        } catch (RuntimeException exception) {
            throw translate(exception, assetId);
        }
    }

    /** Phase 6: the rental-pool view of an asset (used for renters). */
    public RentalPoolAssetSummary getRentalPoolAsset(String assetId) {
        try {
            return inventoryServiceClient.getRentalPoolAsset(assetId);
        } catch (RuntimeException exception) {
            throw translate(exception, assetId);
        }
    }

    /** Loads the asset and answers 400 when it is RETIRED, LOST or IN_TRANSIT (nobody may work on it). */
    public AssetSummary getWorkableAsset(String assetId) {
        AssetSummary asset = getAsset(assetId);
        if (MaintenanceConstants.NOT_WORKABLE_ASSET_STATUSES.contains(asset.getOperationalStatus())) {
            throw new BusinessException("Cannot work on asset " + assetId + " while it is "
                    + asset.getOperationalStatus());
        }
        return asset;
    }

    public AssetSummary updateReadiness(String assetId, ReadinessUpdateRequest request) {
        try {
            return inventoryServiceClient.updateReadiness(assetId, request);
        } catch (RuntimeException exception) {
            throw translate(exception, assetId);
        }
    }

    public void recordExpense(ExpenseRequest request) {
        try {
            inventoryServiceClient.recordExpense(request);
        } catch (RuntimeException exception) {
            throw translate(exception, request.getAssetId());
        }
    }

    public List<Map<String, Object>> listReadiness(String filter) {
        try {
            return inventoryServiceClient.listReadiness(filter);
        } catch (RuntimeException exception) {
            throw translate(exception, filter);
        }
    }

    /** For dashboards: null (and a warning in the log) when inventory-service cannot be reached. */
    public ReadinessSummary getReadinessSummaryOrNull() {
        try {
            return inventoryServiceClient.getReadinessSummary();
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not read the readiness summary from inventory-service: {}", exception.getMessage());
            return null;
        }
    }

    private RuntimeException translate(RuntimeException exception, String assetId) {
        if (exception instanceof FeignException.NotFound) {
            return new ResourceNotFoundException("Asset", assetId);
        }
        if (exception instanceof FeignException.Forbidden forbidden) {
            return new ForbiddenException(readMessage(forbidden, MaintenanceConstants.OTHER_HOSPITAL_ASSET_MESSAGE));
        }
        if (exception instanceof FeignException.BadRequest badRequest) {
            return new BusinessException(readMessage(badRequest, badRequest.getMessage()));
        }
        return new ServiceUnavailableException(MaintenanceConstants.INVENTORY_SERVICE_DOWN_MESSAGE, exception);
    }

    /** inventory-service answers errors as ApiErrorResponse JSON; we pass its "message" on to React. */
    private String readMessage(FeignException exception, String fallbackMessage) {
        try {
            JsonNode body = objectMapper.readTree(exception.contentUTF8());
            if (body != null && body.hasNonNull(MESSAGE_FIELD)) {
                return body.get(MESSAGE_FIELD).asText();
            }
        } catch (Exception parseError) {
            LOGGER.warn("Could not read the error message from inventory-service: {}", parseError.getMessage());
        }
        return fallbackMessage;
    }
}
