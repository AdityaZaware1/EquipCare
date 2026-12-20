package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.RequestPriority;
import com.equipcare.inventory.enums.RequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** An equipment request as React sees it, with its allocations. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestResponse {

    private String requestId;
    private String hospitalId;
    private String requestedBy;
    private String modelId;
    private String equipmentName;
    private String categoryId;
    private String categoryName;
    private int quantity;
    private int fulfilledQuantity;
    private int remainingQuantity;
    private RequestPriority priority;
    private String purpose;
    private LocalDate requiredBy;
    private String specialSpecifications;
    private String notes;
    private RequestStatus status;
    private String decisionNotes;
    private String decidedBy;
    private LocalDateTime decidedAt;
    private LocalDateTime createdAt;
    private List<AllocationResponse> allocations;
}
