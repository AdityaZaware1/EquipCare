package com.equipcare.org.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.org.dto.SettingsRequest;
import com.equipcare.org.dto.SettingsResponse;
import com.equipcare.org.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Platform Policies. Everyone logged in can read; only the Group Admin can change.
 */
@RestController
@RequestMapping("/api/org/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public SettingsResponse getSettings() {
        return settingsService.getSettings();
    }

    @PutMapping
    @PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
    public SettingsResponse updateSettings(@Valid @RequestBody SettingsRequest request) {
        return settingsService.updateSettings(request);
    }
}
