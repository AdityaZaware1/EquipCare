package com.equipcare.inventory;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.inventory.client.MaintenanceServiceClient;
import com.equipcare.inventory.client.OrgServiceClient;
import com.equipcare.inventory.client.RentalServiceClient;
import com.equipcare.inventory.dto.ReadinessUpdateRequest;
import com.equipcare.inventory.dto.RentalStatusRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.CustodyStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.ReadinessCheckType;
import com.equipcare.inventory.enums.RentalStatusAction;
import com.equipcare.inventory.enums.SanitizationStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.RefreshMode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 5 rental-pool API of inventory-service (real temporary PostgreSQL, org-service and maintenance-service mocked).
 *
 * Demo data (V4_1 seed): 8 ready RENTAL_POOL assets EQ-xxx-000101 ... 000108. EQ-DGN-000103 (HOSP-001) is
 * already RESERVED for the demo request RR-000001. EQ-INF-000106 (HOSP-001) is AVAILABLE.
 * Phase 6 (V5_1 seed): EQ-MON-000107 (HOSP-002) is RENTED to EXT-DEMO-01. rental-service is mocked too.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class RentalPoolIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String AVAILABLE_RENTAL_ASSET = "EQ-INF-000106";
    private static final String RESERVED_RENTAL_ASSET = "EQ-DGN-000103";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipmentAssetRepository assetRepository;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private MaintenanceServiceClient maintenanceServiceClient;

    @MockitoBean
    private RentalServiceClient rentalServiceClient;

    @Test
    void renterSeesRentalPoolWithoutPurchaseData() throws Exception {
        mockMvc.perform(get("/api/inventory/rental-pool/assets").header(AUTHORIZATION, renterToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].assetId", hasItem(AVAILABLE_RENTAL_ASSET)))
                .andExpect(jsonPath("$[*].assetId", not(hasItem("EQ-VNT-000003"))))
                .andExpect(jsonPath("$[0].purchaseCost").doesNotExist());

        mockMvc.perform(get("/api/inventory/rental-pool/assets/EQ-VNT-000003").header(AUTHORIZATION, renterToken()))
                .andExpect(status().isNotFound());
    }

    @Test
    void reserveThenReleaseMakesAssetAvailableAgain() throws Exception {
        changeStatus(AVAILABLE_RENTAL_ASSET, RentalStatusAction.RESERVE, renterToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("RESERVED"));

        changeStatus(AVAILABLE_RENTAL_ASSET, RentalStatusAction.RELEASE, renterToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("AVAILABLE"));

        mockMvc.perform(get("/api/inventory/assets/" + AVAILABLE_RENTAL_ASSET + "/history")
                        .header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(jsonPath("$[0].eventType").value("RENTAL_RELEASED"))
                .andExpect(jsonPath("$[1].eventType").value("RENTAL_RESERVED"))
                .andExpect(jsonPath("$[1].referenceId").value("RR-TEST"));
    }

    @Test
    void reserveIsRefusedWhenAlreadyReserved() throws Exception {
        changeStatus(RESERVED_RENTAL_ASSET, RentalStatusAction.RESERVE, renterToken())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Asset EQ-DGN-000103 cannot be reserved for rental while it is RESERVED"));
    }

    @Test
    void reserveIsRefusedWhenNotCertifiedClean() throws Exception {
        EquipmentAsset asset = assetRepository.findById(AVAILABLE_RENTAL_ASSET).orElseThrow();
        asset.setSanitizationStatus(SanitizationStatus.PENDING_SANITIZATION);
        assetRepository.save(asset);

        changeStatus(AVAILABLE_RENTAL_ASSET, RentalStatusAction.RESERVE, renterToken())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Asset EQ-INF-000106 is not ready for rental: it is not certified clean"));
    }

    @Test
    void releaseIsRefusedWhenNotReserved() throws Exception {
        changeStatus(AVAILABLE_RENTAL_ASSET, RentalStatusAction.RELEASE, renterToken())
                .andExpect(status().isBadRequest());
    }

    @Test
    void assetOutsideRentalPoolCannotBeReserved() throws Exception {
        changeStatus("EQ-VNT-000003", RentalStatusAction.RESERVE, renterToken())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Asset is not in the rental pool: EQ-VNT-000003"));
    }

    @Test
    void hospitalManagerOfAnotherHospitalCannotRelease() throws Exception {
        changeStatus(RESERVED_RENTAL_ASSET, RentalStatusAction.RELEASE, hospitalManagerToken("HOSP-002"))
                .andExpect(status().isForbidden());

        changeStatus(RESERVED_RENTAL_ASSET, RentalStatusAction.RELEASE, hospitalManagerToken("HOSP-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("AVAILABLE"));
    }

    @Test
    void inventoryManagerCannotChangeRentalStatus() throws Exception {
        changeStatus(AVAILABLE_RENTAL_ASSET, RentalStatusAction.RESERVE, inventoryManagerToken())
                .andExpect(status().isForbidden());
    }

    // ---------- Phase 6: delivery and return ----------

    @Test
    void fullRentalTripMovesTheAssetAndEndsInChecks() throws Exception {
        changeStatus(RESERVED_RENTAL_ASSET, RentalStatusAction.MARK_DISPATCHED, logisticsToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("IN_TRANSIT"));
        changeStatus(RESERVED_RENTAL_ASSET, RentalStatusAction.MARK_RENTED, logisticsToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("RENTED"));
        EquipmentAsset rentedAsset = assetRepository.findById(RESERVED_RENTAL_ASSET).orElseThrow();
        assertThat(rentedAsset.getCustodyStatus()).isEqualTo(CustodyStatus.WITH_RENTER);
        assertThat(rentedAsset.getCurrentHospitalId()).isEqualTo("HOSP-001");

        changeStatus(RESERVED_RENTAL_ASSET, RentalStatusAction.MARK_RETURN_DISPATCHED, logisticsToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("IN_TRANSIT"));
        RentalStatusRequest returned = new RentalStatusRequest(RentalStatusAction.MARK_RETURNED, "RET-TEST",
                AssetCondition.NEEDS_REPAIR);
        perform(RESERVED_RENTAL_ASSET, returned, hospitalManagerToken("HOSP-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value(not("AVAILABLE")))
                .andExpect(jsonPath("$.maintenanceStatus").value("REQUIRED"))
                .andExpect(jsonPath("$.sanitizationStatus").value("PENDING_SANITIZATION"))
                .andExpect(jsonPath("$.custodyStatus").value("HOSPITAL_CUSTODY"))
                .andExpect(jsonPath("$.condition").value("NEEDS_REPAIR"));

        mockMvc.perform(get("/api/inventory/assets/" + RESERVED_RENTAL_ASSET + "/history")
                        .header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(jsonPath("$[0].eventType").value("RENTAL_RETURNED"))
                .andExpect(jsonPath("$[2].eventType").value("RENTAL_DELIVERED"));
    }

    @Test
    void rentalStepsCannotBeSkippedOrDoneByTheWrongRole() throws Exception {
        changeStatus(AVAILABLE_RENTAL_ASSET, RentalStatusAction.MARK_RENTED, logisticsToken())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Asset EQ-INF-000106 cannot go from AVAILABLE by MARK_RENTED"));
        changeStatus(RESERVED_RENTAL_ASSET, RentalStatusAction.MARK_DISPATCHED, renterToken())
                .andExpect(status().isForbidden());
        changeStatus(RESERVED_RENTAL_ASSET, RentalStatusAction.RESERVE, logisticsToken())
                .andExpect(status().isForbidden());
    }

    @Test
    void rentalAssetBecomingAvailableTellsRentalService() throws Exception {
        EquipmentAsset asset = assetRepository.findById(AVAILABLE_RENTAL_ASSET).orElseThrow();
        asset.setOperationalStatus(OperationalStatus.MAINTENANCE);
        asset.setMaintenanceStatus(MaintenanceStatus.REQUIRED);
        assetRepository.save(asset);

        ReadinessUpdateRequest cleared = ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.MAINTENANCE).maintenanceStatus(MaintenanceStatus.CLEARED).build();
        mockMvc.perform(post("/api/inventory/assets/" + AVAILABLE_RENTAL_ASSET + "/readiness")
                        .header(AUTHORIZATION, maintenanceToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cleared)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationalStatus").value("AVAILABLE"));

        verify(rentalServiceClient).notifyAssetReady(AVAILABLE_RENTAL_ASSET);
    }

    @Test
    void rentalServiceDownDoesNotBreakTheReadinessUpdate() throws Exception {
        EquipmentAsset asset = assetRepository.findById(AVAILABLE_RENTAL_ASSET).orElseThrow();
        asset.setOperationalStatus(OperationalStatus.MAINTENANCE);
        asset.setMaintenanceStatus(MaintenanceStatus.REQUIRED);
        assetRepository.save(asset);
        doThrow(new RuntimeException("Connection refused")).when(rentalServiceClient).notifyAssetReady(anyString());

        ReadinessUpdateRequest cleared = ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.MAINTENANCE).maintenanceStatus(MaintenanceStatus.CLEARED).build();
        mockMvc.perform(post("/api/inventory/assets/" + AVAILABLE_RENTAL_ASSET + "/readiness")
                        .header(AUTHORIZATION, maintenanceToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cleared)))
                .andExpect(status().isOk());
        assertThat(assetRepository.findById(AVAILABLE_RENTAL_ASSET).orElseThrow().getOperationalStatus())
                .isEqualTo(OperationalStatus.AVAILABLE);
    }

    private ResultActions changeStatus(String assetId, RentalStatusAction action, String token) throws Exception {
        return perform(assetId, new RentalStatusRequest(action, "RR-TEST"), token);
    }

    private ResultActions perform(String assetId, RentalStatusRequest body, String token) throws Exception {
        return mockMvc.perform(post("/api/inventory/assets/" + assetId + "/rental-status")
                .header(AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private String renterToken() {
        return bearer(new AuthenticatedUser("EXT-DEMO-01", RoleConstants.EXTERNAL_RENTER, null, "Test Renter"));
    }

    private String logisticsToken() {
        return bearer(new AuthenticatedUser("EMP-009", RoleConstants.LOGISTICS, null, "Test Logistics"));
    }

    private String maintenanceToken() {
        return bearer(new AuthenticatedUser("EMP-006", RoleConstants.MAINTENANCE, null, "Test Maintenance"));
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
