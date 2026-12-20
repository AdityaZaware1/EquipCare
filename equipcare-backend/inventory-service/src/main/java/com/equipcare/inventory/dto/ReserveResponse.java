package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.Criticality;
import com.equipcare.inventory.enums.RecordStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A hospital reserve rule plus its LIVE evaluation (worked out on every request). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReserveResponse {

    private String reserveId;
    private String hospitalId;
    private String categoryId;
    private String categoryName;
    private String modelId;
    /** Null when the rule covers the whole category. */
    private String equipmentName;
    private int minimumQuantity;
    private int reservePercentage;
    private Criticality criticality;
    private LocalDate effectiveDate;
    private String approvedBy;
    private RecordStatus status;
    private LocalDateTime createdAt;

    // ---- Live evaluation (see ReserveEvaluator) ----
    /** Units at the hospital that count for this rule (not RENTAL_POOL, not RETIRED/LOST). */
    private int currentCount;
    /** Of those, the units that can be used right now (not reserved, in transit, in maintenance ...). */
    private int usableCount;
    /** max(minimumQuantity, ceil(currentCount x reservePercentage / 100)). */
    private int requiredMinimum;
    /** True when an ACTIVE rule has fewer usable units than requiredMinimum. */
    private boolean violated;
}
