package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The optional filters of GET /api/inventory/assets, collected in one object.
 * Spring fills it from the query string, for example ?hospitalId=HOSP-001&poolType=FIXED_RESERVE.
 * Every field is optional: null = "do not filter on this".
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetFilter {

    /** A hospital id, or "CENTRAL" for the central warehouse. */
    private String hospitalId;
    private String categoryId;
    private String modelId;
    private PoolType poolType;
    private OperationalStatus operationalStatus;
    private AssetCondition condition;
    /** Part of the asset id, serial number or equipment name (upper/lower case does not matter). */
    private String search;
}
