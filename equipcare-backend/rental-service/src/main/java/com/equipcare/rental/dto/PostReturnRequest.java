package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body sent to maintenance-service: POST /api/maintenance/internal/post-return. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostReturnRequest {

    private String assetId;
    private String hospitalId;
    private String rentalId;
    /** EXCELLENT / GOOD / NEEDS_REPAIR / DAMAGED, as seen on receipt. */
    private String condition;
    private String notes;
}
