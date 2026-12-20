package com.equipcare.org.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.org.constants.OrgConstants;
import com.equipcare.org.dto.SettingsRequest;
import com.equipcare.org.dto.SettingsResponse;
import com.equipcare.org.entity.SystemSetting;
import com.equipcare.org.enums.AuditAction;
import com.equipcare.org.mapper.SettingsMapper;
import com.equipcare.org.repository.SystemSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Platform Policies: read and update the single settings row.
 */
@Service
public class SettingsService {

    private final SystemSettingRepository systemSettingRepository;
    private final AuditLogService auditLogService;
    private final Clock clock;

    public SettingsService(SystemSettingRepository systemSettingRepository,
                           AuditLogService auditLogService,
                           Clock clock) {
        this.systemSettingRepository = systemSettingRepository;
        this.auditLogService = auditLogService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SettingsResponse getSettings() {
        return SettingsMapper.toSettingsResponse(findSettingsRow());
    }

    /** Saves new settings. The three pool ratios must add up to 100. */
    @Transactional
    public SettingsResponse updateSettings(SettingsRequest request) {
        int poolRatioSum = request.getPoolRatioFixedReserve()
                + request.getPoolRatioInternalSharing()
                + request.getPoolRatioRental();
        if (poolRatioSum != OrgConstants.POOL_RATIO_TOTAL) {
            throw new BusinessException(OrgConstants.POOL_RATIO_MESSAGE);
        }

        SystemSetting setting = findSettingsRow();
        setting.setOrganizationName(request.getOrganizationName().trim());
        setting.setOwnershipModel(request.getOwnershipModel().trim());
        setting.setExternalRentalEnabled(request.getExternalRentalEnabled());
        setting.setAutoReturnOnTransfer(request.getAutoReturnOnTransfer());
        setting.setCalibrationWarningDays(request.getCalibrationWarningDays());
        setting.setPoolRatioFixedReserve(request.getPoolRatioFixedReserve());
        setting.setPoolRatioInternalSharing(request.getPoolRatioInternalSharing());
        setting.setPoolRatioRental(request.getPoolRatioRental());
        setting.setCostAllocationPolicy(request.getCostAllocationPolicy().trim());
        setting.setCentralStorageName(request.getCentralStorageName().trim());
        setting.setUpdatedAt(LocalDateTime.now(clock));
        setting.setUpdatedBy(CurrentUserHelper.getCurrentUser().getUserId());
        systemSettingRepository.save(setting);

        auditLogService.recordOwnAction(AuditAction.SETTINGS_UPDATED, OrgConstants.ENTITY_SETTINGS,
                String.valueOf(OrgConstants.SETTINGS_ROW_ID), "Updated platform policies");
        return SettingsMapper.toSettingsResponse(setting);
    }

    private SystemSetting findSettingsRow() {
        return systemSettingRepository.findById(OrgConstants.SETTINGS_ROW_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Settings", OrgConstants.SETTINGS_ROW_ID));
    }
}
