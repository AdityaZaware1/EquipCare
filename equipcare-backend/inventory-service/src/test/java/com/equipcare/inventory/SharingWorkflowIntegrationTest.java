package com.equipcare.inventory;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.inventory.client.OrgServiceClient;
import com.equipcare.inventory.dto.CreateRequestRequest;
import com.equipcare.inventory.dto.DecisionRequest;
import com.equipcare.inventory.dto.DeliverRequest;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.dto.ReasonRequest;
import com.equipcare.inventory.dto.ReceiptRequest;
import com.equipcare.inventory.dto.SchedulePickupRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.EquipmentRequest;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.CustodyStatus;
import com.equipcare.inventory.enums.ExpenseType;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.ReceivingCondition;
import com.equipcare.inventory.enums.RequestDecision;
import com.equipcare.inventory.enums.RequestPriority;
import com.equipcare.inventory.enums.RequestStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.equipcare.inventory.repository.EquipmentRequestRepository;
import com.equipcare.inventory.repository.ExpenseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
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
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for the Phase 3 sharing workflow: request -> eligible stock -> allocation -> transfer -> receipt.
 *
 * Same set-up as InventoryServiceIntegrationTest (real temporary PostgreSQL, org-service mocked), but the
 * database is reset before EVERY test (RefreshMode.BEFORE_EACH_TEST_METHOD), so each test starts from the demo data.
 *
 * Demo data used:
 *   REQ-000001: HOSP-002 wants 1 x MOD-002. Eligible: EQ-VNT-000009 at HOSP-001 (no reserve rule for MOD-002).
 *   REQ-000002: HOSP-003 wants 2 x MOD-001. Eligible: EQ-VNT-000008 (central),
 *               EQ-VNT-000003 (HOSP-001, reserve RES-001 leaves room for 1), EQ-VNT-000006 (HOSP-002, reserve leaves 0).
 *   EQ-VNT-000001 is FIXED_RESERVE (never eligible).
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class SharingWorkflowIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private Clock clock;

    @Autowired
    private EquipmentAssetRepository assetRepository;

    @Autowired
    private EquipmentRequestRepository requestRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    /** Every hospital is ACTIVE. Distances: HOSP-001 = 10 km, HOSP-002 = 20 km, HOSP-003 = 30 km. */
    @BeforeEach
    void mockHospitals() {
        when(orgServiceClient.getHospital(anyString()))
                .thenReturn(new HospitalSummary("HOSP-002", "Test Hospital", "TST", "ACTIVE", 20));
        when(orgServiceClient.listHospitals()).thenReturn(List.of(
                new HospitalSummary("HOSP-001", "Hospital One", "H1", "ACTIVE", 10),
                new HospitalSummary("HOSP-002", "Hospital Two", "H2", "ACTIVE", 20),
                new HospitalSummary("HOSP-003", "Hospital Three", "H3", "ACTIVE", 30)));
    }

    // ------------------------------------------------------------------
    // Requests and eligible stock
    // ------------------------------------------------------------------

    @Test
    void hospitalManagerSubmitsRequest() throws Exception {
        CreateRequestRequest body = CreateRequestRequest.builder()
                .modelId("MOD-003")
                .quantity(1)
                .priority(RequestPriority.URGENT)
                .purpose("Extra ICU bed")
                .build();

        // The seed has REQ-000001 and REQ-000002, so the next id is REQ-000003. requiredBy = today + 3 days.
        perform(post("/api/inventory/requests"), hospitalManagerToken("HOSP-002"), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value("REQ-000003"))
                .andExpect(jsonPath("$.hospitalId").value("HOSP-002"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.remainingQuantity").value(1))
                .andExpect(jsonPath("$.requiredBy").value(LocalDate.now(clock).plusDays(3).toString()));

        verify(orgServiceClient).createAuditLog(any());
        verify(orgServiceClient).createNotification(any());
    }

    @Test
    void eligibleStockRespectsReserveSafeMaxPick() throws Exception {
        mockMvc.perform(get("/api/inventory/requests/REQ-000002/eligible-stock")
                        .header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingQuantity").value(2))
                .andExpect(jsonPath("$.totalEligible").value(3))
                .andExpect(jsonPath("$.sources", hasSize(3)))
                // 1. central warehouse first: no reserve floor
                .andExpect(jsonPath("$.sources[0].sourceHospitalId").doesNotExist())
                .andExpect(jsonPath("$.sources[0].safeMaxPick").value(1))
                // 2. HOSP-001 (10 km): RES-001 keeps 2 of its 3 usable MOD-001 units -> 1 may go
                .andExpect(jsonPath("$.sources[1].sourceHospitalId").value("HOSP-001"))
                .andExpect(jsonPath("$.sources[1].safeMaxPick").value(1))
                .andExpect(jsonPath("$.sources[1].reserveNote").value("Reserve floor: keep 2 of 3"))
                // 3. HOSP-002 (20 km): RES-002 keeps 2 of its 2 usable units -> nothing may go
                .andExpect(jsonPath("$.sources[2].sourceHospitalId").value("HOSP-002"))
                .andExpect(jsonPath("$.sources[2].safeMaxPick").value(0))
                .andExpect(jsonPath("$.sources[2].assets[0].eligibility.eligible").value(true));
    }

    @Test
    void eligibleStockExcludesRequestingHospital() throws Exception {
        // HOSP-001 itself has an eligible MOD-001 unit (EQ-VNT-000003); it must not be offered back to HOSP-001.
        CreateRequestRequest body = CreateRequestRequest.builder()
                .modelId("MOD-001").quantity(1).purpose("Backup ventilator").build();
        String requestId = readString(perform(post("/api/inventory/requests"), hospitalManagerToken("HOSP-001"), body),
                "$.requestId");

        mockMvc.perform(get("/api/inventory/requests/" + requestId + "/eligible-stock")
                        .header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[*].sourceHospitalId", not(hasItem("HOSP-001"))))
                .andExpect(jsonPath("$.totalEligible").value(2));
    }

    // ------------------------------------------------------------------
    // Allocation
    // ------------------------------------------------------------------

    @Test
    void allocateGroupsBySourceAndReservesAssets() throws Exception {
        // One unit from the central warehouse and one from HOSP-001 = 2 sources = 2 allocations + 2 transfers.
        allocate("REQ-000002", List.of("EQ-VNT-000008", "EQ-VNT-000003"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.fulfilledQuantity").value(2))
                .andExpect(jsonPath("$.allocations", hasSize(2)))
                .andExpect(jsonPath("$.allocations[0].status").value("PENDING_DISPATCH"))
                .andExpect(jsonPath("$.allocations[0].transferStatus").value("PENDING_LOGISTICS"))
                .andExpect(jsonPath("$.allocations[1].transferStatus").value("PENDING_LOGISTICS"));

        EquipmentAsset centralAsset = assetRepository.findById("EQ-VNT-000008").orElseThrow();
        EquipmentAsset hospitalAsset = assetRepository.findById("EQ-VNT-000003").orElseThrow();
        assertThat(centralAsset.getOperationalStatus()).isEqualTo(OperationalStatus.RESERVED);
        assertThat(hospitalAsset.getOperationalStatus()).isEqualTo(OperationalStatus.RESERVED);
        assertThat(centralAsset.getCurrentAllocationId()).isNotNull();
        assertThat(centralAsset.getCurrentAllocationId()).isNotEqualTo(hospitalAsset.getCurrentAllocationId());
    }

    @Test
    void allocatingPartOfTheQuantityGivesPartiallyApproved() throws Exception {
        allocate("REQ-000002", List.of("EQ-VNT-000008"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_APPROVED"))
                .andExpect(jsonPath("$.remainingQuantity").value(1));
    }

    @Test
    void allocatingIneligibleAssetReturns400() throws Exception {
        // EQ-VNT-000001 is a protected FIXED_RESERVE unit.
        allocate("REQ-000002", List.of("EQ-VNT-000001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("Asset EQ-VNT-000001 is not eligible")));
    }

    @Test
    void allocatingBelowSourceReserveReturns400() throws Exception {
        // EQ-VNT-000006 is eligible, but HOSP-002 would go below its reserve floor.
        allocate("REQ-000002", List.of("EQ-VNT-000006"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("Reserve breach at HOSP-002")));
    }

    @Test
    void cancelBeforeDispatchRevertsAssetsAndRequest() throws Exception {
        String allocationId = readString(allocate("REQ-000002", List.of("EQ-VNT-000008")), "$.allocations[0].allocationId");

        perform(post("/api/inventory/allocations/" + allocationId + "/cancel"), inventoryManagerToken(),
                new ReasonRequest("Wrong unit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.transferStatus").value("CANCELLED"));

        EquipmentAsset asset = assetRepository.findById("EQ-VNT-000008").orElseThrow();
        assertThat(asset.getOperationalStatus()).isEqualTo(OperationalStatus.AVAILABLE);
        assertThat(asset.getCurrentAllocationId()).isNull();
        EquipmentRequest request = requestRepository.findById("REQ-000002").orElseThrow();
        assertThat(request.getStatus()).isEqualTo(RequestStatus.PENDING);
        assertThat(request.getFulfilledQuantity()).isZero();
    }

    // ------------------------------------------------------------------
    // Transfer and receipt
    // ------------------------------------------------------------------

    @Test
    void fullHappyPathMovesAssetToDestination() throws Exception {
        String transferId = allocateAndDeliver();

        perform(post("/api/inventory/transfers/" + transferId + "/receipt"), hospitalManagerToken("HOSP-002"),
                new ReceiptRequest(true, ReceivingCondition.GOOD, "All fine"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECEIVED"))
                .andExpect(jsonPath("$.timeline[4].done").value(true));

        EquipmentAsset asset = assetRepository.findById("EQ-VNT-000009").orElseThrow();
        assertThat(asset.getCurrentHospitalId()).isEqualTo("HOSP-002");
        assertThat(asset.getOperationalStatus()).isEqualTo(OperationalStatus.AVAILABLE);
        assertThat(asset.getCustodyStatus()).isEqualTo(CustodyStatus.HOSPITAL_CUSTODY);
        assertThat(asset.getCurrentAllocationId()).isNull();
        assertThat(asset.getLocationLabel()).isEqualTo("TST Receiving Pool");

        // The transport cost of the delivery became a TRANSPORTATION expense.
        assertThat(expenseRepository.findByAssetId("EQ-VNT-000009"))
                .anyMatch(expense -> expense.getExpenseType() == ExpenseType.TRANSPORTATION);

        // The receiving Hospital Manager got a hospital-targeted notification.
        verify(orgServiceClient, atLeastOnce()).createNotification(
                argThat(notification -> "HOSP-002".equals(notification.getTargetHospitalId())));

        mockMvc.perform(get("/api/inventory/requests/REQ-000001").header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(jsonPath("$.allocations[0].status").value("COMPLETED"));
    }

    @Test
    void receiptRejectQuarantinesAssetAndRevertsRequest() throws Exception {
        String transferId = allocateAndDeliver();

        perform(post("/api/inventory/transfers/" + transferId + "/receipt"), hospitalManagerToken("HOSP-002"),
                new ReceiptRequest(false, ReceivingCondition.DAMAGED, "Cracked screen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXCEPTION"))
                .andExpect(jsonPath("$.exceptionType").value("DAMAGED"));

        EquipmentAsset asset = assetRepository.findById("EQ-VNT-000009").orElseThrow();
        assertThat(asset.getOperationalStatus()).isEqualTo(OperationalStatus.QUARANTINED);
        assertThat(asset.getInspectionStatus()).isEqualTo(InspectionStatus.FAILED);
        assertThat(asset.getAssetCondition()).isEqualTo(AssetCondition.DAMAGED);
        assertThat(asset.getMaintenanceStatus()).isEqualTo(MaintenanceStatus.REQUIRED);
        EquipmentRequest request = requestRepository.findById("REQ-000001").orElseThrow();
        assertThat(request.getStatus()).isEqualTo(RequestStatus.PENDING);
        assertThat(request.getFulfilledQuantity()).isZero();
    }

    @Test
    void hospitalManagerCannotReceiveTransferForAnotherHospital() throws Exception {
        String transferId = allocateAndDeliver();

        // The transfer goes to HOSP-002; a manager of HOSP-003 must get 403.
        perform(post("/api/inventory/transfers/" + transferId + "/receipt"), hospitalManagerToken("HOSP-003"),
                new ReceiptRequest(true, ReceivingCondition.GOOD, null))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** REQ-000001 gets EQ-VNT-000009, then logistics schedules, dispatches and delivers it (cost 1500). */
    private String allocateAndDeliver() throws Exception {
        String transferId = readString(allocate("REQ-000001", List.of("EQ-VNT-000009")), "$.allocations[0].transferId");
        String transferUrl = "/api/inventory/transfers/" + transferId;

        perform(post(transferUrl + "/schedule-pickup"), logisticsToken(), new SchedulePickupRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKUP_SCHEDULED"));
        perform(post(transferUrl + "/dispatch"), logisticsToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"));
        assertThat(assetRepository.findById("EQ-VNT-000009").orElseThrow().getOperationalStatus())
                .isEqualTo(OperationalStatus.IN_TRANSIT);
        perform(post(transferUrl + "/deliver"), logisticsToken(),
                new DeliverRequest(ReceivingCondition.GOOD, new BigDecimal("1500")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));
        return transferId;
    }

    private ResultActions allocate(String requestId, List<String> assetIds) throws Exception {
        DecisionRequest decision = DecisionRequest.builder()
                .decision(RequestDecision.ALLOCATE)
                .assetIds(assetIds)
                .build();
        return perform(post("/api/inventory/requests/" + requestId + "/decision"), inventoryManagerToken(), decision);
    }

    /** Sends a POST with a JSON body (or no body when body is null). */
    private ResultActions perform(MockHttpServletRequestBuilder request,
                                  String token,
                                  Object body) throws Exception {
        request.header(AUTHORIZATION, token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        }
        return mockMvc.perform(request);
    }

    private String readString(ResultActions result, String jsonPath) throws Exception {
        String json = result.andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, jsonPath);
    }

    private String inventoryManagerToken() {
        return bearer(new AuthenticatedUser("EMP-002", RoleConstants.INVENTORY_MANAGER, null, "Test Inventory"));
    }

    private String logisticsToken() {
        return bearer(new AuthenticatedUser("EMP-009", RoleConstants.LOGISTICS, null, "Test Logistics"));
    }

    private String hospitalManagerToken(String hospitalId) {
        return bearer(new AuthenticatedUser("EMP-005", RoleConstants.HOSPITAL_MANAGER, hospitalId, "Test Manager"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
