package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The part of org-service's SettingsResponse (GET /api/org/settings) that inventory-service needs.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettingsSummary {

    /** Calibration due within this many days = "due soon" alert. */
    private Integer calibrationWarningDays;
}
