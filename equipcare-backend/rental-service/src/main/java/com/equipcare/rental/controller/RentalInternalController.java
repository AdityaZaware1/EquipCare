package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.RentalCallbackRequest;
import com.equipcare.rental.dto.RentalResponse;
import com.equipcare.rental.dto.ReturnResponse;
import com.equipcare.rental.service.RentalCallbackService;
import com.equipcare.rental.service.RentalDeliveryJobService;
import com.equipcare.rental.service.ReturnCompletionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Calls from the other services ("callbacks"), each allowed only for the caller's role:
 *   logistics-service (LOGISTICS): dispatched / delivered / arrived;
 *   inventory-service (MAINTENANCE, SANITIZATION, INVENTORY MANAGER): "this rental asset is ready again".
 * Plus the manual "create the missing delivery job" fallback for Inventory Manager / Group Admin.
 */
@RestController
@RequestMapping("/api/rental/internal")
public class RentalInternalController {

    private final RentalCallbackService callbackService;
    private final ReturnCompletionService completionService;
    private final RentalDeliveryJobService deliveryJobService;

    public RentalInternalController(RentalCallbackService callbackService,
                                    ReturnCompletionService completionService,
                                    RentalDeliveryJobService deliveryJobService) {
        this.callbackService = callbackService;
        this.completionService = completionService;
        this.deliveryJobService = deliveryJobService;
    }

    /** Body { returnId } only for the return pickup leg; the body may be empty for the delivery leg. */
    @PostMapping("/rentals/{rentalId}/dispatched")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public RentalResponse rentalDispatched(@PathVariable String rentalId,
                                           @RequestBody(required = false) RentalCallbackRequest request) {
        String returnId = null;
        if (request != null) {
            returnId = request.getReturnId();
        }
        return callbackService.markDispatched(rentalId, returnId);
    }

    @PostMapping("/rentals/{rentalId}/delivered")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public RentalResponse rentalDelivered(@PathVariable String rentalId) {
        return callbackService.markDelivered(rentalId);
    }

    @PostMapping("/returns/{returnId}/arrived")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public ReturnResponse returnArrived(@PathVariable String returnId) {
        return callbackService.markReturnArrived(returnId);
    }

    @PostMapping("/assets/{assetId}/ready")
    @PreAuthorize(RoleConstants.IS_RENTAL_ASSET_READY_NOTIFIER)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assetReady(@PathVariable String assetId) {
        completionService.completeWhenAssetReady(assetId);
    }

    /** For rentals approved before Phase 6 (no delivery job yet). */
    @PostMapping("/rentals/{rentalId}/create-delivery-job")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER_OR_GROUP_ADMIN)
    public RentalResponse createDeliveryJob(@PathVariable String rentalId) {
        return deliveryJobService.createMissingDeliveryJob(rentalId);
    }
}
