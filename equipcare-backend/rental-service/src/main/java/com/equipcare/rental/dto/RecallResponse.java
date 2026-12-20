package com.equipcare.rental.dto;

import com.equipcare.rental.enums.RecallUrgency;
import com.equipcare.rental.enums.ReturnStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A recall as React sees it: every column + the rental's display name, renter and the return's status. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecallResponse {

    private String recallId;
    private String rentalId;
    private String returnId;
    private String hospitalId;
    private String assetId;
    private String displayName;
    private String renterId;
    private String renterName;
    private String reason;
    private RecallUrgency urgency;
    private String notes;
    private String recalledBy;
    private LocalDateTime recalledAt;
    private ReturnStatus returnStatus;
}
