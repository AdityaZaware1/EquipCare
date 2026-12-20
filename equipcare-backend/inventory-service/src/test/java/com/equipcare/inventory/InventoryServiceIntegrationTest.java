package com.equipcare.inventory;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.inventory.client.OrgServiceClient;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.dto.ReclassifyRequest;
import com.equipcare.inventory.dto.RegisterAssetsRequest;
import com.equipcare.inventory.dto.UsageRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.UsageAction;
import com.equipcare.inventory.repository.AssetHistoryRepository;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.equipcare.inventory.repository.ExpenseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for inventory-service.
 *
 * They start the whole Spring Boot app against a REAL, temporary PostgreSQL 16 (zonky embedded database),
 * so Flyway (tables + demo data), JPA and security are all tested together.
 * org-service is NOT running, so its Feign client is replaced by a Mockito mock.
 *
 * Demo data used (from db/seed): HOSP-001 has EQ-VNT-000001/2/3 (model MOD-001),
 * HOSP-003 has only EQ-VNT-000007 (blocked: inspection PENDING, calibration EXPIRED), EQ-VNT-000008 is in the central warehouse.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY)
class InventoryServiceIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentAssetRepository assetRepository;

    @Autowired
    private AssetHistoryRepository assetHistoryRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    /** Every hospital the tests ask about exists and is ACTIVE. Settings are not mocked, so the fallback is used. */
    @BeforeEach
    void mockActiveHospitals() {
        when(orgServiceClient.getHospital(anyString()))
                .thenReturn(new HospitalSummary("HOSP-001", "Test Hospital", "TST", "ACTIVE", 10));
    }

    @Test
    void registrationCreatesNextAssetIdsWithHistoryAndExpense() throws Exception {
        RegisterAssetsRequest request = buildRegisterRequest(List.of("TEST-SN-A1", "TEST-SN-A2"));

        // The Phase 5 seed (V4_1) moves the sequence past its reserved block 101-108, so new assets get 109 and 110.
        mockMvc.perform(post("/api/inventory/assets/batch")
                        .header(AUTHORIZATION, inventoryManagerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].assetId").value("EQ-VNT-000109"))
                .andExpect(jsonPath("$[1].assetId").value("EQ-VNT-000110"))
                .andExpect(jsonPath("$[0].operationalStatus").value("AVAILABLE"))
                .andExpect(jsonPath("$[0].custodyStatus").value("CENTRAL_WAREHOUSE"))
                .andExpect(jsonPath("$[0].shareable").value(true))
                .andExpect(jsonPath("$[1].condition").value("GOOD"));

        assertThat(assetHistoryRepository.findByAssetIdOrderByEventAtDescHistoryIdDesc("EQ-VNT-000109"))
                .hasSize(1)
                .allMatch(history -> history.getEventType() == AssetEventType.ASSET_REGISTERED);
        assertThat(expenseRepository.findByAssetId("EQ-VNT-000109")).hasSize(1);
        assertThat(expenseRepository.findByAssetId("EQ-VNT-000110")).hasSize(1);
        verify(orgServiceClient).createAuditLog(any());
    }

    @Test
    void duplicateSerialNumberIgnoringCaseReturns400() throws Exception {
        // "SN-MED-VNT-1001" already exists in the demo data.
        RegisterAssetsRequest request = buildRegisterRequest(List.of("sn-med-vnt-1001"));
        request.setQuantity(1);
        request.setConditions(List.of(AssetCondition.EXCELLENT));

        mockMvc.perform(post("/api/inventory/assets/batch")
                        .header(AUTHORIZATION, inventoryManagerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Serial number sn-med-vnt-1001 already exists"));
    }

    @Test
    void fixedReserveWithoutHospitalReturns400() throws Exception {
        RegisterAssetsRequest request = buildRegisterRequest(List.of("TEST-SN-B1", "TEST-SN-B2"));
        request.setPoolType(PoolType.FIXED_RESERVE);

        mockMvc.perform(post("/api/inventory/assets/batch")
                        .header(AUTHORIZATION, inventoryManagerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A hospital is required for Fixed Reserve equipment"));
    }

    @Test
    void hospitalManagerCannotReadAnotherHospitalsAsset() throws Exception {
        // EQ-VNT-000005 is at HOSP-002; the manager belongs to HOSP-001.
        mockMvc.perform(get("/api/inventory/assets/EQ-VNT-000005")
                        .header(AUTHORIZATION, hospitalManagerToken("HOSP-001")))
                .andExpect(status().isForbidden());
    }

    @Test
    void hospitalManagerAssetListIsForcedToOwnHospital() throws Exception {
        // The manager asks for HOSP-002, but must still get only HOSP-001 assets.
        mockMvc.perform(get("/api/inventory/assets")
                        .param("hospitalId", "HOSP-002")
                        .header(AUTHORIZATION, hospitalManagerToken("HOSP-001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].currentHospitalId", everyItem(is("HOSP-001"))));
    }

    @Test
    void startUseOnBlockedAssetReturns400() throws Exception {
        // EQ-VNT-000007 at HOSP-003 is blocked (inspection PENDING, calibration expired).
        UsageRequest request = new UsageRequest(UsageAction.START_USE, "ICU Bed 4", null);

        mockMvc.perform(post("/api/inventory/assets/EQ-VNT-000007/usage")
                        .header(AUTHORIZATION, hospitalManagerToken("HOSP-003"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reserveEvaluationNumbers() throws Exception {
        // RES-001: HOSP-001, model MOD-001, minimum 2, 60%. HOSP-001 has 3 usable MOD-001 units.
        //   required = max(2, ceil(3 x 60 / 100) = 2) = 2  -> not violated.
        // RES-003: HOSP-003, whole category, minimum 2. HOSP-003 has 1 unit, and it is blocked (not usable).
        //   required = max(2, ceil(1 x 60 / 100) = 1) = 2, usable 0 -> violated.
        mockMvc.perform(get("/api/inventory/reserves").header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reserveId").value("RES-001"))
                .andExpect(jsonPath("$[0].currentCount").value(3))
                .andExpect(jsonPath("$[0].usableCount").value(3))
                .andExpect(jsonPath("$[0].requiredMinimum").value(2))
                .andExpect(jsonPath("$[0].violated").value(false))
                .andExpect(jsonPath("$[2].reserveId").value("RES-003"))
                .andExpect(jsonPath("$[2].currentCount").value(1))
                .andExpect(jsonPath("$[2].usableCount").value(0))
                .andExpect(jsonPath("$[2].requiredMinimum").value(2))
                .andExpect(jsonPath("$[2].violated").value(true));
    }

    @Test
    void reclassifyReservedAssetReturns400() throws Exception {
        // Phase 3 will set RESERVED during allocation; here we set it directly in the database.
        EquipmentAsset asset = assetRepository.findById("EQ-VNT-000008").orElseThrow();
        asset.setOperationalStatus(OperationalStatus.RESERVED);
        assetRepository.save(asset);

        ReclassifyRequest request = new ReclassifyRequest(PoolType.RENTAL_POOL, null, "test");
        mockMvc.perform(post("/api/inventory/assets/EQ-VNT-000008/reclassify")
                        .header(AUTHORIZATION, inventoryManagerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cannot reclassify while status is RESERVED"));
    }

    /** A valid batch of model MOD-001 (category code VNT) for the central warehouse. */
    private RegisterAssetsRequest buildRegisterRequest(List<String> serialNumbers) {
        return RegisterAssetsRequest.builder()
                .modelId("MOD-001")
                .quantity(serialNumbers.size())
                .poolType(PoolType.INTERNAL_SHARING)
                .serialNumbers(serialNumbers)
                .conditions(List.of(AssetCondition.EXCELLENT, AssetCondition.GOOD).subList(0, serialNumbers.size()))
                .purchaseDate(LocalDate.of(2026, 12, 1))
                .purchaseCost(new BigDecimal("32000"))
                .maintenanceRequired(true)
                .calibrationRequired(true)
                .inspectionRequired(true)
                .initialInspectionStatus(InspectionStatus.PASSED)
                .initialCalibrationStatus(CalibrationStatus.VALID)
                .build();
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
