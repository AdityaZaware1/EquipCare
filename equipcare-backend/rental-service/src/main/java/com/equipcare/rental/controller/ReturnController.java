package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.ConfirmReceiptRequest;
import com.equipcare.rental.dto.CreateRecallRequest;
import com.equipcare.rental.dto.CreateReturnRequest;
import com.equipcare.rental.dto.RecallResponse;
import com.equipcare.rental.dto.ReturnResponse;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.service.RecallService;
import com.equipcare.rental.service.ReturnCompletionService;
import com.equipcare.rental.service.ReturnReceiptService;
import com.equipcare.rental.service.ReturnRequestService;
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

/** Returns and recalls: request (renter), recall (Hospital Manager), receipt and completion (Hospital Manager). */
@RestController
@RequestMapping("/api/rental")
public class ReturnController {

    private final ReturnRequestService returnRequestService;
    private final RecallService recallService;
    private final ReturnReceiptService receiptService;
    private final ReturnCompletionService completionService;

    public ReturnController(ReturnRequestService returnRequestService,
                            RecallService recallService,
                            ReturnReceiptService receiptService,
                            ReturnCompletionService completionService) {
        this.returnRequestService = returnRequestService;
        this.recallService = recallService;
        this.receiptService = receiptService;
        this.completionService = completionService;
    }

    /** The body may be empty: pickup at the delivery address, no preferred date. */
    @PostMapping("/rentals/{rentalId}/return")
    @PreAuthorize(RoleConstants.IS_EXTERNAL_RENTER)
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponse requestReturn(@PathVariable String rentalId,
                                        @Valid @RequestBody(required = false) CreateReturnRequest request) {
        CreateReturnRequest body = request;
        if (body == null) {
            body = new CreateReturnRequest();
        }
        return returnRequestService.requestReturn(rentalId, body);
    }

    @PostMapping("/rentals/{rentalId}/recall")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    @ResponseStatus(HttpStatus.CREATED)
    public RecallResponse recall(@PathVariable String rentalId, @Valid @RequestBody CreateRecallRequest request) {
        return recallService.recall(rentalId, request);
    }

    @GetMapping("/returns")
    @PreAuthorize(RoleConstants.IS_CATALOG_VIEWER)
    public List<ReturnResponse> listReturns(@RequestParam(required = false) ReturnStatus status) {
        return returnRequestService.listReturns(status);
    }

    @GetMapping("/recalls")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER_ADMIN_OR_HOSPITAL_MANAGER)
    public List<RecallResponse> listRecalls() {
        return recallService.listRecalls();
    }

    @PostMapping("/returns/{returnId}/confirm-receipt")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public ReturnResponse confirmReceipt(@PathVariable String returnId,
                                         @Valid @RequestBody ConfirmReceiptRequest request) {
        return receiptService.confirmReceipt(returnId, request);
    }

    /** Manual fallback when the automatic "asset ready" call did not arrive. The body may be empty. */
    @PostMapping("/returns/{returnId}/complete")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public ReturnResponse completeReturn(@PathVariable String returnId) {
        return completionService.completeByHospitalManager(returnId);
    }
}
