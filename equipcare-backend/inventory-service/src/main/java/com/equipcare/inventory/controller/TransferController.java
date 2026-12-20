package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.DeliverRequest;
import com.equipcare.inventory.dto.DispatchRequest;
import com.equipcare.inventory.dto.ReceiptRequest;
import com.equipcare.inventory.dto.SchedulePickupRequest;
import com.equipcare.inventory.dto.TransferExceptionRequest;
import com.equipcare.inventory.dto.TransferResponse;
import com.equipcare.inventory.enums.TransferStatus;
import com.equipcare.inventory.service.TransferReceiptService;
import com.equipcare.inventory.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Transfers: logistics moves the equipment, the destination Hospital Manager confirms receipt.
 * Hospital Managers only see transfers coming to their own hospital (checked in the services).
 */
@RestController
@RequestMapping("/api/inventory/transfers")
public class TransferController {

    private final TransferService transferService;
    private final TransferReceiptService transferReceiptService;

    public TransferController(TransferService transferService, TransferReceiptService transferReceiptService) {
        this.transferService = transferService;
        this.transferReceiptService = transferReceiptService;
    }

    /** Both filters are optional. */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_TRANSFER_VIEWER)
    public List<TransferResponse> listTransfers(@RequestParam(required = false) TransferStatus status,
                                                @RequestParam(required = false) String destinationHospitalId) {
        return transferService.listTransfers(status, destinationHospitalId);
    }

    @GetMapping("/{transferId}")
    @PreAuthorize(RoleConstants.IS_TRANSFER_VIEWER)
    public TransferResponse getTransfer(@PathVariable String transferId) {
        return transferService.getTransfer(transferId);
    }

    /** The body is optional (empty = default vehicle, pickup today). */
    @PostMapping("/{transferId}/schedule-pickup")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public TransferResponse schedulePickup(@PathVariable String transferId,
                                           @Valid @RequestBody(required = false) SchedulePickupRequest body) {
        SchedulePickupRequest pickupRequest = body;
        if (pickupRequest == null) {
            pickupRequest = new SchedulePickupRequest();
        }
        return transferService.schedulePickup(transferId, pickupRequest);
    }

    /** The body { vehicleDetails } is optional. */
    @PostMapping("/{transferId}/dispatch")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public TransferResponse dispatch(@PathVariable String transferId,
                                     @Valid @RequestBody(required = false) DispatchRequest body) {
        return transferService.dispatch(transferId, body == null ? null : body.getVehicleDetails());
    }

    /** The body is optional (empty = condition GOOD, no transport cost). */
    @PostMapping("/{transferId}/deliver")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public TransferResponse deliver(@PathVariable String transferId,
                                    @Valid @RequestBody(required = false) DeliverRequest body) {
        DeliverRequest deliverRequest = body;
        if (deliverRequest == null) {
            deliverRequest = new DeliverRequest();
        }
        return transferService.deliver(transferId, deliverRequest);
    }

    @PostMapping("/{transferId}/exception")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public TransferResponse reportException(@PathVariable String transferId,
                                            @Valid @RequestBody TransferExceptionRequest body) {
        return transferService.reportException(transferId, body);
    }

    @PostMapping("/{transferId}/receipt")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public TransferResponse confirmReceipt(@PathVariable String transferId, @Valid @RequestBody ReceiptRequest body) {
        return transferReceiptService.confirmReceipt(transferId, body);
    }
}
