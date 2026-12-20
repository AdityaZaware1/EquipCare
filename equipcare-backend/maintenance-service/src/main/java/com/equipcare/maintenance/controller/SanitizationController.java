package com.equipcare.maintenance.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.maintenance.dto.CreateSanitizationRequestRequest;
import com.equipcare.maintenance.dto.InternalSanitizationRequest;
import com.equipcare.maintenance.dto.SanitizationQueueResponse;
import com.equipcare.maintenance.dto.SanitizationRecordResponse;
import com.equipcare.maintenance.dto.SanitizationRequestResponse;
import com.equipcare.maintenance.dto.SanitizeAssetRequest;
import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import com.equipcare.maintenance.service.SanitizationQueueService;
import com.equipcare.maintenance.service.SanitizationRequestService;
import com.equipcare.maintenance.service.SanitizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Sanitization requests, the sanitization queue, "sanitize & certify", and the certificate registry. */
@RestController
@RequestMapping("/api/maintenance/sanitization")
public class SanitizationController {

    private final SanitizationRequestService requestService;
    private final SanitizationService sanitizationService;
    private final SanitizationQueueService queueService;

    public SanitizationController(SanitizationRequestService requestService,
                                  SanitizationService sanitizationService,
                                  SanitizationQueueService queueService) {
        this.requestService = requestService;
        this.sanitizationService = sanitizationService;
        this.queueService = queueService;
    }

    /** Phase 6: renters may list too, but only see the requests they raised. */
    @GetMapping("/requests")
    @PreAuthorize(RoleConstants.IS_SANITIZATION_REQUEST_VIEWER)
    public List<SanitizationRequestResponse> listRequests(
            @RequestParam(required = false) SanitizationRequestStatus status) {
        return requestService.listRequests(status);
    }

    /** Hospital Manager for an own-hospital asset; Phase 6: renter for a device of their own ACTIVE rental. */
    @PostMapping("/requests")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER_OR_EXTERNAL_RENTER)
    @ResponseStatus(HttpStatus.CREATED)
    public SanitizationRequestResponse createRequest(@Valid @RequestBody CreateSanitizationRequestRequest request) {
        return requestService.createRequest(request);
    }

    /** Called by inventory-service (with the Hospital Manager's token) after "release for sanitization". */
    @PostMapping("/requests/internal")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    @ResponseStatus(HttpStatus.CREATED)
    public SanitizationRequestResponse createInternalRequest(@Valid @RequestBody InternalSanitizationRequest request) {
        return requestService.createInternalRequest(request);
    }

    /** The body may be empty: protocol defaults to app.sanitization.default-protocol. */
    @PostMapping("/assets/{assetId}")
    @PreAuthorize(RoleConstants.IS_SANITIZATION)
    public SanitizationRecordResponse sanitizeAsset(@PathVariable String assetId,
                                                    @Valid @RequestBody(required = false) SanitizeAssetRequest request) {
        SanitizeAssetRequest body = request;
        if (body == null) {
            body = new SanitizeAssetRequest();
        }
        return sanitizationService.sanitizeAsset(assetId, body);
    }

    @GetMapping("/certificates")
    @PreAuthorize(RoleConstants.IS_SANITIZATION_VIEWER)
    public List<SanitizationRecordResponse> listCertificates(@RequestParam(required = false) String assetId) {
        return sanitizationService.listCertificates(assetId);
    }

    @GetMapping("/queue")
    @PreAuthorize(RoleConstants.IS_SANITIZATION)
    public SanitizationQueueResponse getQueue() {
        return queueService.getQueue();
    }
}
