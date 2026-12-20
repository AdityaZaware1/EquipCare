package com.equipcare.rental.dto;

import com.equipcare.rental.enums.RentalStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A rental as React sees it: every column + display name and hospital name, plus (Phase 6) the extension
 * summary, the open return and the actions the CURRENT user may take (computed on the server).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalResponse {

    private String rentalId;
    private String requestId;
    private String contractNo;
    private String renterId;
    private String renterName;
    private String catalogItemId;
    private String displayName;
    private String assetId;
    private String hospitalId;
    private String hospitalName;
    private String facilityName;
    private String deliveryAddress;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalCost;
    private RentalStatus status;
    private String deliveryJobId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- Phase 6 ----
    /** Phase 6: how many extensions the rental has, and the newest one (null when there are none). */
    private int extensionCount;
    private ExtensionResponse latestExtension;
    /** The return that is not finished yet (null when there is none). */
    private ReturnResponse activeReturn;
    private boolean canExtend;
    private boolean canReturn;
    private boolean canRecall;
}
