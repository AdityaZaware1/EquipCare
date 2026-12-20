package com.equipcare.inventory;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.constants.SecurityConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.inventory.client.MaintenanceServiceClient;
import com.equipcare.inventory.client.OrgServiceClient;
import com.equipcare.inventory.client.RentalServiceClient;
import com.equipcare.inventory.dto.AutoTicketsRequest;
import com.equipcare.inventory.dto.AutoTicketsResult;
import com.equipcare.inventory.entity.AssetHistory;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.AutoTicketKind;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.repository.AssetHistoryRepository;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.RefreshMode;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 7: the ASSET_SCHEDULE_CHECK job with a fixed clock ("today" = 2026-12-20). org-service (settings:
 * fallback of 14 warning days) and maintenance-service are Mockito mocks.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class AssetScheduleCheckIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 20);

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(TODAY.atTime(1, 0).atZone(ZONE).toInstant(), ZONE);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentAssetRepository assetRepository;

    @Autowired
    private AssetHistoryRepository historyRepository;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private MaintenanceServiceClient maintenanceServiceClient;

    @MockitoBean
    private RentalServiceClient rentalServiceClient;

    @Test
    void calibrationStatusesChangeOnceAndDueItemsAreSentToMaintenance() throws Exception {
        when(maintenanceServiceClient.createAutoTickets(any())).thenReturn(new AutoTicketsResult());
        List<EquipmentAsset> calibratedAssets = findAvailableCalibratedAssets();
        EquipmentAsset dueSoonAsset = calibratedAssets.get(0);
        EquipmentAsset expiredAsset = calibratedAssets.get(1);
        setCalibration(dueSoonAsset, TODAY.plusDays(5));
        setCalibration(expiredAsset, TODAY.minusDays(3));

        runJob().andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS"));

        assertThat(reload(dueSoonAsset).getCalibrationStatus()).isEqualTo(CalibrationStatus.DUE_SOON);
        assertThat(reload(dueSoonAsset).getOperationalStatus()).isEqualTo(OperationalStatus.AVAILABLE);
        EquipmentAsset expired = reload(expiredAsset);
        assertThat(expired.getCalibrationStatus()).isEqualTo(CalibrationStatus.EXPIRED);
        assertThat(expired.getOperationalStatus()).isEqualTo(OperationalStatus.CALIBRATION_DUE);
        AssetHistory history = historyRepository.findByAssetIdOrderByEventAtDescHistoryIdDesc(expired.getAssetId()).get(0);
        assertThat(history.getEventType()).isEqualTo(AssetEventType.CALIBRATION_STATUS_CHANGED);
        assertThat(history.getPerformedBy()).isEqualTo(SecurityConstants.SYSTEM_USER_ID);

        ArgumentCaptor<AutoTicketsRequest> ticketCaptor = ArgumentCaptor.forClass(AutoTicketsRequest.class);
        verify(maintenanceServiceClient).createAutoTickets(ticketCaptor.capture());
        assertThat(ticketCaptor.getValue().getItems()).anyMatch(item -> item.getAssetId().equals(expired.getAssetId())
                && item.getJobKind() == AutoTicketKind.CALIBRATION);

        // Second run: nothing changes any more, so no new calibration notification either.
        runJob().andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value(org.hamcrest.Matchers.containsString("0 calibration statuses changed")));
    }

    @Test
    void failingMaintenanceServiceMakesTheRunFailedButKeepsStatusChanges() throws Exception {
        when(maintenanceServiceClient.createAutoTickets(any())).thenThrow(feign.FeignException.class);
        EquipmentAsset expiredAsset = findAvailableCalibratedAssets().get(0);
        setCalibration(expiredAsset, TODAY.minusDays(3));

        runJob().andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"));
        assertThat(reload(expiredAsset).getCalibrationStatus()).isEqualTo(CalibrationStatus.EXPIRED);

        mockMvc.perform(get("/api/inventory/scheduler/jobs").header(AUTHORIZATION, adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobName").value("ASSET_SCHEDULE_CHECK"))
                .andExpect(jsonPath("$[0].lastRun.status").value("FAILED"));
        mockMvc.perform(get("/api/inventory/scheduler/runs").header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(status().isForbidden());
    }

    private List<EquipmentAsset> findAvailableCalibratedAssets() {
        List<EquipmentAsset> assets = new ArrayList<>();
        for (EquipmentAsset asset : assetRepository.findAllByOrderByAssetIdAsc()) {
            if (asset.isCalibrationRequired() && asset.getOperationalStatus() == OperationalStatus.AVAILABLE) {
                assets.add(asset);
            }
        }
        assertThat(assets).as("demo data has calibrated AVAILABLE assets").hasSizeGreaterThanOrEqualTo(2);
        return assets;
    }

    private void setCalibration(EquipmentAsset asset, LocalDate nextCalibrationDate) {
        asset.setCalibrationStatus(CalibrationStatus.VALID);
        asset.setNextCalibrationDate(nextCalibrationDate);
        asset.setUpdatedAt(LocalDateTime.now());
        assetRepository.save(asset);
    }

    private EquipmentAsset reload(EquipmentAsset asset) {
        return assetRepository.findById(asset.getAssetId()).orElseThrow();
    }

    private ResultActions runJob() throws Exception {
        return mockMvc.perform(post("/api/inventory/scheduler/run")
                .header(AUTHORIZATION, adminToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("jobName", "ASSET_SCHEDULE_CHECK"))));
    }

    private String adminToken() {
        return bearer(new AuthenticatedUser("EMP-001", RoleConstants.GROUP_ADMIN, null, "Test Admin"));
    }

    private String inventoryManagerToken() {
        return bearer(new AuthenticatedUser("EMP-002", RoleConstants.INVENTORY_MANAGER, null, "Test Inventory"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
