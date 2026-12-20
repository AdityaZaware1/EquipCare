package com.equipcare.org.mapper;

import com.equipcare.org.dto.SettingsResponse;
import com.equipcare.org.entity.SystemSetting;

/** Converts the SystemSetting entity into the JSON object sent to React. */
public final class SettingsMapper {

    private SettingsMapper() {
    }

    public static SettingsResponse toSettingsResponse(SystemSetting setting) {
        return SettingsResponse.builder()
                .organizationName(setting.getOrganizationName())
                .ownershipModel(setting.getOwnershipModel())
                .externalRentalEnabled(setting.getExternalRentalEnabled())
                .autoReturnOnTransfer(setting.getAutoReturnOnTransfer())
                .calibrationWarningDays(setting.getCalibrationWarningDays())
                .poolRatioFixedReserve(setting.getPoolRatioFixedReserve())
                .poolRatioInternalSharing(setting.getPoolRatioInternalSharing())
                .poolRatioRental(setting.getPoolRatioRental())
                .costAllocationPolicy(setting.getCostAllocationPolicy())
                .centralStorageName(setting.getCentralStorageName())
                .updatedAt(setting.getUpdatedAt())
                .updatedBy(setting.getUpdatedBy())
                .build();
    }
}
