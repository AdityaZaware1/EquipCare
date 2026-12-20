package com.equipcare.logistics.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.logistics.dto.DeliveryNotesRequest;
import com.equipcare.logistics.dto.DeliveryResponse;
import com.equipcare.logistics.dto.OtpSentResponse;
import com.equipcare.logistics.dto.StageChangeRequest;
import com.equipcare.logistics.dto.VerifyOtpRequest;
import com.equipcare.logistics.service.DeliveryQueryService;
import com.equipcare.logistics.service.DeliveryStageService;
import com.equipcare.logistics.service.DeliveryVerificationService;
import com.equipcare.logistics.service.OtpService;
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

/** Deliveries: lists, tracking, stage changes, notes, OTP verification (logistics) and OTP resend (receiver). */
@RestController
@RequestMapping("/api/logistics/deliveries")
public class DeliveryController {

    private final DeliveryQueryService queryService;
    private final DeliveryStageService stageService;
    private final DeliveryVerificationService verificationService;
    private final OtpService otpService;

    public DeliveryController(DeliveryQueryService queryService,
                              DeliveryStageService stageService,
                              DeliveryVerificationService verificationService,
                              OtpService otpService) {
        this.queryService = queryService;
        this.stageService = stageService;
        this.verificationService = verificationService;
        this.otpService = otpService;
    }

    /** ?status=active (not delivered yet) or ?status=completed; empty = all. */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_LOGISTICS_OR_GROUP_ADMIN)
    public List<DeliveryResponse> listDeliveries(@RequestParam(required = false) String status) {
        return queryService.listDeliveries(status);
    }

    /** Logistics / admin, or the receiver (checked in the service). */
    @GetMapping("/{deliveryId}")
    @PreAuthorize(RoleConstants.IS_DELIVERY_VIEWER)
    public DeliveryResponse getDelivery(@PathVariable String deliveryId) {
        return queryService.getDelivery(deliveryId);
    }

    /** Both legs of a rental: renters their own, Hospital Managers their hospital's (checked in the service). */
    @GetMapping("/by-rental/{rentalId}")
    @PreAuthorize(RoleConstants.IS_DELIVERY_VIEWER)
    public List<DeliveryResponse> listByRental(@PathVariable String rentalId) {
        return queryService.listByRental(rentalId);
    }

    @PostMapping("/{deliveryId}/stage")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public DeliveryResponse advanceStage(@PathVariable String deliveryId,
                                         @Valid @RequestBody StageChangeRequest request) {
        return stageService.advanceStage(deliveryId, request.getStage());
    }

    @PostMapping("/{deliveryId}/notes")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public DeliveryResponse updateNotes(@PathVariable String deliveryId,
                                        @Valid @RequestBody DeliveryNotesRequest request) {
        return stageService.updateNotes(deliveryId, request.getNotes());
    }

    @PostMapping("/{deliveryId}/verify-otp")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public DeliveryResponse verifyOtp(@PathVariable String deliveryId, @Valid @RequestBody VerifyOtpRequest request) {
        return verificationService.verifyOtp(deliveryId, request.getOtp());
    }

    /** Only the receiver (renter / owning Hospital Manager, checked in the service). The body may be empty. */
    @PostMapping("/{deliveryId}/resend-otp")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER_OR_EXTERNAL_RENTER)
    public OtpSentResponse resendOtp(@PathVariable String deliveryId) {
        return otpService.resendOtp(deliveryId);
    }
}
