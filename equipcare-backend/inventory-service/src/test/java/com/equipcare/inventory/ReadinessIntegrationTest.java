package com.equipcare.inventory;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.inventory.client.MaintenanceServiceClient;
import com.equipcare.inventory.client.OrgServiceClient;
import com.equipcare.inventory.dto.ExpenseRequest;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.dto.ReadinessUpdateRequest;
import com.equipcare.inventory.dto.UsageRequest;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.CostCenter;
import com.equipcare.inventory.enums.ExpenseType;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.ReadinessCheckType;
import com.equipcare.inventory.enums.UsageAction;
import com.equipcare.inventory.repository.ExpenseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.RefreshMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 4 readiness API of inventory-service (real temporary PostgreSQL, org-service and maintenance-service mocked).
 *
 * Demo data: EQ-VNT-000007 (HOSP-003) is clean but inspection PENDING and calibration EXPIRED (V3_1 seed).
 * EQ-VNT-000008 (central) and EQ-VNT-000003 (HOSP-001) are fully cleared and AVAILABLE.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class ReadinessIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ExpenseRepository expenseRepository;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private MaintenanceServiceClient maintenanceServiceClient;

    @BeforeEach
    void mockHospitals() {
        when(orgServiceClient.getHospital(anyString()))
                .thenReturn(new HospitalSummary("HOSP-001", "Hospital One", "H1", "ACTIVE", 10));
    }

    @Test
    void inspectionPassedThenCalibrationValidMakesAssetAvailable() throws Exception {
        perform(post("/api/inventory/assets/EQ-VNT-000007/readiness"), maintenanceToken(),
                inspection(InspectionStatus.PASSED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inspectionStatus").value("PASSED"))
                // still blocked: the calibration has expired
                .andExpect(jsonPath("$.operationalStatus").value("CALIBRATION_DUE"));

        ReadinessUpdateRequest calibration = ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.CALIBRATION).calibrationStatus(CalibrationStatus.VALID)
                .referenceId("CAL-000009").build();
        perform(post("/api/inventory/assets/EQ-VNT-000007/readiness"), maintenanceToken(), calibration)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("AVAILABLE"))
                .andExpect(jsonPath("$.maintenanceBlocked").value(false));

        mockMvc.perform(get("/api/inventory/assets/EQ-VNT-000007/history").header(AUTHORIZATION, maintenanceToken()))
                .andExpect(jsonPath("$[0].eventType").value("BIOMED_CALIBRATION"))
                .andExpect(jsonPath("$[0].referenceId").value("CAL-000009"));
    }

    @Test
    void inspectionFailedQuarantinesAndNeedsRepair() throws Exception {
        perform(post("/api/inventory/assets/EQ-VNT-000008/readiness"), maintenanceToken(),
                inspection(InspectionStatus.FAILED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("QUARANTINED"))
                .andExpect(jsonPath("$.condition").value("NEEDS_REPAIR"));

        mockMvc.perform(get("/api/inventory/readiness?filter=QUARANTINED").header(AUTHORIZATION, maintenanceToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].assetId", hasItem("EQ-VNT-000008")));
        mockMvc.perform(get("/api/inventory/readiness/summary").header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quarantined").value(1))
                .andExpect(jsonPath("$.inspectionPending").value(2));
    }

    @Test
    void sanitizationRoleCannotRecordInspection() throws Exception {
        perform(post("/api/inventory/assets/EQ-VNT-000008/readiness"), sanitizationToken(),
                inspection(InspectionStatus.PASSED))
                .andExpect(status().isForbidden());
    }

    @Test
    void hospitalManagerMayOnlyMarkOwnAssetMaintenanceRequired() throws Exception {
        ReadinessUpdateRequest required = ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.MAINTENANCE).maintenanceStatus(MaintenanceStatus.REQUIRED).build();

        perform(post("/api/inventory/assets/EQ-VNT-000003/readiness"), hospitalManagerToken("HOSP-001"), required)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("MAINTENANCE"));
        // Another hospital's asset -> 403
        perform(post("/api/inventory/assets/EQ-VNT-000006/readiness"), hospitalManagerToken("HOSP-001"), required)
                .andExpect(status().isForbidden());
        // Anything other than "maintenance REQUIRED" -> 403
        perform(post("/api/inventory/assets/EQ-VNT-000003/readiness"), hospitalManagerToken("HOSP-001"),
                inspection(InspectionStatus.PASSED))
                .andExpect(status().isForbidden());
    }

    @Test
    void maintenanceExpenseIsRecorded() throws Exception {
        ExpenseRequest expense = ExpenseRequest.builder()
                .expenseType(ExpenseType.MAINTENANCE).costCenter(CostCenter.CENTRAL_BIOMED)
                .assetId("EQ-VNT-000003").amount(new BigDecimal("1500")).referenceId("MNT-000009").build();

        perform(post("/api/inventory/expenses"), maintenanceToken(), expense)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hospitalId").value("HOSP-001"))
                .andExpect(jsonPath("$.currency").value("INR"));
        assertThat(expenseRepository.findByAssetId("EQ-VNT-000003"))
                .anyMatch(row -> "MNT-000009".equals(row.getReferenceId()));
    }

    @Test
    void releaseForSanitizationSucceedsWhenMaintenanceServiceIsDown() throws Exception {
        doThrow(new RuntimeException("Connection refused"))
                .when(maintenanceServiceClient).createInternalSanitizationRequest(any());
        String hospitalManager = hospitalManagerToken("HOSP-001");

        perform(post("/api/inventory/assets/EQ-VNT-000003/usage"), hospitalManager,
                new UsageRequest(UsageAction.START_USE, "ICU Bed 1", null))
                .andExpect(status().isOk());
        perform(post("/api/inventory/assets/EQ-VNT-000003/usage"), hospitalManager,
                new UsageRequest(UsageAction.RELEASE_FOR_SANITIZATION, null, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("SANITIZATION_PENDING"));

        verify(maintenanceServiceClient).createInternalSanitizationRequest(
                argThat(request -> "EQ-VNT-000003".equals(request.getAssetId())
                        && "HOSP-001".equals(request.getHospitalId())));
    }

    private ReadinessUpdateRequest inspection(InspectionStatus result) {
        return ReadinessUpdateRequest.builder().checkType(ReadinessCheckType.INSPECTION).inspectionStatus(result).build();
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        request.header(AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
        return mockMvc.perform(request);
    }

    private String maintenanceToken() {
        return bearer(new AuthenticatedUser("EMP-007", RoleConstants.MAINTENANCE, null, "Test Maintenance"));
    }

    private String sanitizationToken() {
        return bearer(new AuthenticatedUser("EMP-013", RoleConstants.SANITIZATION, null, "Test Sanitization"));
    }

    private String inventoryManagerToken() {
        return bearer(new AuthenticatedUser("EMP-002", RoleConstants.INVENTORY_MANAGER, null, "Test Inventory"));
    }

    private String hospitalManagerToken(String hospitalId) {
        return bearer(new AuthenticatedUser("EMP-004", RoleConstants.HOSPITAL_MANAGER, hospitalId, "Test Manager"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
