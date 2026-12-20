package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.exception.ServiceUnavailableException;
import com.equipcare.rental.client.InventoryServiceClient;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.RentalStatusChangeRequest;
import com.equipcare.rental.enums.RentalStatusAction;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every call to inventory-service goes through here, so failures always become the same clear errors:
 *   inventory 400 -> 400 with inventory's message, 403 -> 403, 404 -> 404,
 *   anything else (service down, timeout, 5xx) -> 503.
 *
 * Because submit / cancel / reject run inside a @Transactional method, any of these errors also ROLLS BACK
 * our own changes (contract: never keep a request the asset does not reflect).
 * Lists use the "...OrNull" methods instead: a list must still open when inventory-service is down.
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

    /**
     * All rental-pool assets by asset id (ONE call for a whole list).
     * Returns null (and logs a warning) when inventory-service cannot be reached.
     */
    public Map<String, RentalAssetView> getRentalPoolByAssetIdOrNull() {
        try {
            List<RentalAssetView> assets = inventoryServiceClient.listRentalPoolAssets(null);
            Map<String, RentalAssetView> assetsById = new HashMap<>();
            if (assets != null) {
                for (RentalAssetView asset : assets) {
                    assetsById.put(asset.getAssetId(), asset);
                }
            }
            return assetsById;
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not read rental-pool assets from inventory-service: {}", exception.getMessage());
            return null;
        }
    }

    /** The rental-pool assets of one hospital (for "publishable assets"). Errors are translated. */
    public List<RentalAssetView> listRentalPoolAssets(String hospitalId) {
        try {
            return inventoryServiceClient.listRentalPoolAssets(hospitalId);
        } catch (RuntimeException exception) {
            throw translate(exception, hospitalId);
        }
    }

    /** One rental-pool asset. Inventory answers 404 when it is not in the rental pool: we turn that into 400. */
    public RentalAssetView getRentalPoolAsset(String assetId) {
        try {
            return inventoryServiceClient.getRentalPoolAsset(assetId);
        } catch (FeignException.NotFound notFound) {
            throw new BusinessException(String.format(RentalConstants.NOT_RENTAL_POOL_MESSAGE, assetId));
        } catch (RuntimeException exception) {
            throw translate(exception, assetId);
        }
    }

    /** Holds the device for a rental request. Inventory refuses (400) when it is not available or not ready. */
    public void reserve(String assetId, String requestId) {
        changeRentalStatus(assetId, RentalStatusAction.RESERVE, requestId);
    }

    /** Frees the device again after a cancel or a rejection. */
    public void release(String assetId, String requestId) {
        changeRentalStatus(assetId, RentalStatusAction.RELEASE, requestId);
    }

    /** Phase 6: a driver was assigned to the delivery. RESERVED -> IN_TRANSIT. */
    public void markDispatched(String assetId, String rentalId) {
        changeRentalStatus(assetId, RentalStatusAction.MARK_DISPATCHED, rentalId);
    }

    /** Phase 6: the renter gave the OTP. IN_TRANSIT -> RENTED (custody WITH_RENTER). */
    public void markRented(String assetId, String rentalId) {
        changeRentalStatus(assetId, RentalStatusAction.MARK_RENTED, rentalId);
    }

    /** Phase 6: a driver was assigned to the return pickup. RENTED -> IN_TRANSIT. */
    public void markReturnDispatched(String assetId, String returnId) {
        changeRentalStatus(assetId, RentalStatusAction.MARK_RETURN_DISPATCHED, returnId);
    }

    /** Phase 6: the Hospital Manager confirmed receipt. Back in hospital custody, maintenance + sanitization due. */
    public void markReturned(String assetId, String returnId, String condition) {
        changeRentalStatus(assetId, RentalStatusAction.MARK_RETURNED, returnId, condition);
    }

    private void changeRentalStatus(String assetId, RentalStatusAction action, String referenceId) {
        changeRentalStatus(assetId, action, referenceId, null);
    }

    private void changeRentalStatus(String assetId, RentalStatusAction action, String referenceId, String condition) {
        RentalStatusChangeRequest request = RentalStatusChangeRequest.builder()
                .action(action)
                .referenceId(referenceId)
                .condition(condition)
                .build();
        try {
            inventoryServiceClient.changeRentalStatus(assetId, request);
        } catch (RuntimeException exception) {
            throw translate(exception, assetId);
        }
    }

    private RuntimeException translate(RuntimeException exception, String assetId) {
        if (exception instanceof FeignException.NotFound) {
            return new ResourceNotFoundException("Asset", assetId);
        }
        if (exception instanceof FeignException.Forbidden forbidden) {
            return new ForbiddenException(readMessage(forbidden, RentalConstants.OTHER_HOSPITAL_ASSET_MESSAGE));
        }
        if (exception instanceof FeignException.BadRequest badRequest) {
            return new BusinessException(readMessage(badRequest, badRequest.getMessage()));
        }
        return new ServiceUnavailableException(RentalConstants.INVENTORY_SERVICE_DOWN_MESSAGE, exception);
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
