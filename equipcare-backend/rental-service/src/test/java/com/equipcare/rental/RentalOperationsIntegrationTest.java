package com.equipcare.rental;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.rental.client.InventoryServiceClient;
import com.equipcare.rental.client.LogisticsServiceClient;
import com.equipcare.rental.client.MaintenanceServiceClient;
import com.equipcare.rental.client.OrgServiceClient;
import com.equipcare.rental.dto.AssetStatusSummary;
import com.equipcare.rental.dto.ConfirmReceiptRequest;
import com.equipcare.rental.dto.CreateExtensionRequest;
import com.equipcare.rental.dto.CreateRecallRequest;
import com.equipcare.rental.dto.LogisticsJobSummary;
import com.equipcare.rental.dto.PostReturnResult;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.RentalCallbackRequest;
import com.equipcare.rental.dto.RentalDecisionRequest;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.LogisticsJobPriority;
import com.equipcare.rental.enums.LogisticsJobType;
import com.equipcare.rental.enums.RecallUrgency;
import com.equipcare.rental.enums.RentalRequestStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.RentalStatusAction;
import com.equipcare.rental.enums.ReturnCondition;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.RentalRequestRepository;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 6 rental operations: logistics callbacks, extensions, returns, recalls and post-return completion.
 * Real temporary PostgreSQL; inventory, org, logistics and maintenance services are Mockito mocks.
 *
 * Demo data (V2_1 seed): RNT-000101 of EXT-DEMO-01 is ACTIVE: catalog item RC-000007 (HOSP-002, 1800/day),
 * asset EQ-MON-000107, 2026-12-15 .. 2026-12-24, total 18000. The PENDING request RR-000001 (HOSP-001,
 * RC-000003 / EQ-DGN-000103) can be approved to get a rental AWAITING_DISPATCH.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class RentalOperationsIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String DEMO_RENTER = "EXT-DEMO-01";
    private static final String ACTIVE_RENTAL = "RNT-000101";
    private static final String ACTIVE_RENTAL_ITEM = "RC-000007";
    private static final String ACTIVE_RENTAL_ASSET = "EQ-MON-000107";
    private static final String OWNER_HOSPITAL = "HOSP-002";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RentalRepository rentalRepository;

    @Autowired
    private RentalRequestRepository requestRepository;

    @Autowired
    private CatalogItemRepository catalogItemRepository;

    @MockitoBean
    private InventoryServiceClient inventoryServiceClient;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private LogisticsServiceClient logisticsServiceClient;

    @MockitoBean
    private MaintenanceServiceClient maintenanceServiceClient;

    @BeforeEach
    void mockOtherServices() {
        when(logisticsServiceClient.createJob(any())).thenReturn(new LogisticsJobSummary("LJ-TEST", "PENDING"));
        when(inventoryServiceClient.changeRentalStatus(anyString(), any()))
                .thenReturn(new AssetStatusSummary("any", "IN_TRANSIT"));
        when(maintenanceServiceClient.createPostReturnChecks(any()))
                .thenReturn(new PostReturnResult("MT-TEST", "SR-TEST"));
        when(orgServiceClient.listHospitals()).thenReturn(List.of());
    }

    // ---------- delivery callbacks ----------

    @Test
    void dispatchedAndDeliveredCallbacksMakeTheRentalActive() throws Exception {
        perform(post("/api/rental/requests/RR-000001/decision"), hospitalManagerToken("HOSP-001"),
                new RentalDecisionRequest(true, null))
                .andExpect(status().isOk());
        String rentalId = "RNT-000102";

        perform(post("/api/rental/internal/rentals/" + rentalId + "/delivered"), logisticsToken(), null)
                .andExpect(status().isBadRequest());
        perform(post("/api/rental/internal/rentals/" + rentalId + "/dispatched"), renterToken(DEMO_RENTER), null)
                .andExpect(status().isForbidden());

        perform(post("/api/rental/internal/rentals/" + rentalId + "/dispatched"), logisticsToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISPATCHED"));
        perform(post("/api/rental/internal/rentals/" + rentalId + "/delivered"), logisticsToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        assertThat(catalogItemRepository.findById("RC-000003").orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.RENTED);
        verify(inventoryServiceClient).changeRentalStatus(eq("EQ-DGN-000103"), argThat(request ->
                request.getAction() == RentalStatusAction.MARK_DISPATCHED));
        verify(inventoryServiceClient).changeRentalStatus(eq("EQ-DGN-000103"), argThat(request ->
                request.getAction() == RentalStatusAction.MARK_RENTED));
    }

    @Test
    void rentalOfTheRenterShowsTheActionFlags() throws Exception {
        mockMvc.perform(get("/api/rental/rentals/" + ACTIVE_RENTAL).header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.deliveryJobId").value("LJ-000001"))
                .andExpect(jsonPath("$.canExtend").value(true))
                .andExpect(jsonPath("$.canReturn").value(true))
                .andExpect(jsonPath("$.canRecall").value(false))
                .andExpect(jsonPath("$.extensionCount").value(0));
        mockMvc.perform(get("/api/rental/rentals/" + ACTIVE_RENTAL).header(AUTHORIZATION, hospitalManagerToken(OWNER_HOSPITAL)))
                .andExpect(jsonPath("$.canRecall").value(true))
                .andExpect(jsonPath("$.canReturn").value(false));
    }

    // ---------- extensions ----------

    @Test
    void approvedExtensionMovesTheEndDateAndAddsTheCost() throws Exception {
        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/extensions"), renterToken(DEMO_RENTER),
                new CreateExtensionRequest(LocalDate.of(2026, 12, 27), "Patient needs longer monitoring"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.extensionId").value("EXT-000001"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.addedDays").value(3))
                .andExpect(jsonPath("$.addedCost").value(5400));
        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/extensions"), renterToken(DEMO_RENTER),
                new CreateExtensionRequest(LocalDate.of(2026, 12, 28), null))
                .andExpect(status().isBadRequest());

        perform(post("/api/rental/extensions/EXT-000001/decision"), hospitalManagerToken("HOSP-001"),
                new RentalDecisionRequest(true, null))
                .andExpect(status().isForbidden());
        perform(post("/api/rental/extensions/EXT-000001/decision"), hospitalManagerToken(OWNER_HOSPITAL),
                new RentalDecisionRequest(true, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        Rental rental = rentalRepository.findById(ACTIVE_RENTAL).orElseThrow();
        assertThat(rental.getEndDate()).isEqualTo(LocalDate.of(2026, 12, 27));
        assertThat(rental.getTotalCost()).isEqualByComparingTo(new BigDecimal("23400"));
        verify(orgServiceClient).createNotification(argThat(notification ->
                OWNER_HOSPITAL.equals(notification.getTargetHospitalId())
                        && notification.getTargetRoles().contains(RoleConstants.HOSPITAL_MANAGER)));
        verify(orgServiceClient).createNotification(argThat(notification ->
                DEMO_RENTER.equals(notification.getTargetUserId())));
    }

    @Test
    void extensionLongerThanTheMaximumIsRefused() throws Exception {
        // Start 2026-12-15 + 90 days inclusive ends 2027-03-14, so 2027-03-15 is one day too many.
        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/extensions"), renterToken(DEMO_RENTER),
                new CreateExtensionRequest(LocalDate.of(2027, 3, 15), null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("90")));
        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/extensions"), renterToken("EXT-DEMO-02"),
                new CreateExtensionRequest(LocalDate.of(2026, 12, 27), null))
                .andExpect(status().isForbidden());
    }

    // ---------- returns ----------

    @Test
    void returnRequestCreatesPickupJobAndChangesStatuses() throws Exception {
        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/return"), renterToken(DEMO_RENTER),
                Map.of("reason", "Patient discharged"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.returnId").value("RET-000001"))
                .andExpect(jsonPath("$.rentalId").value(ACTIVE_RENTAL))
                .andExpect(jsonPath("$.returnType").value("CUSTOMER_REQUEST"))
                .andExpect(jsonPath("$.status").value("RETURN_REQUESTED"))
                .andExpect(jsonPath("$.pickupJobId").value("LJ-TEST"));

        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getStatus())
                .isEqualTo(RentalStatus.RETURN_REQUESTED);
        assertThat(catalogItemRepository.findById(ACTIVE_RENTAL_ITEM).orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.RETURN_IN_PROGRESS);
        verify(logisticsServiceClient).createJob(argThat(job ->
                job.getJobType() == LogisticsJobType.RETURN_PICKUP && "RET-000001".equals(job.getReturnId())
                        && job.getPriority() == LogisticsJobPriority.NORMAL));
        mockMvc.perform(get("/api/rental/rentals/" + ACTIVE_RENTAL).header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(jsonPath("$.activeReturn.returnId").value("RET-000001"))
                .andExpect(jsonPath("$.canReturn").value(false));
    }

    @Test
    void returnIsRolledBackWhenLogisticsIsDown() throws Exception {
        when(logisticsServiceClient.createJob(any())).thenThrow(new RuntimeException("Connection refused"));

        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/return"), renterToken(DEMO_RENTER), null)
                .andExpect(status().isServiceUnavailable());
        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getStatus()).isEqualTo(RentalStatus.ACTIVE);
        assertThat(catalogItemRepository.findById(ACTIVE_RENTAL_ITEM).orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.RENTED);
    }

    @Test
    void recallByAnotherHospitalIsForbiddenAndByOwnerIsUrgent() throws Exception {
        CreateRecallRequest recall = new CreateRecallRequest("Needed for an emergency", RecallUrgency.CRITICAL, null);
        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/recall"), hospitalManagerToken("HOSP-001"), recall)
                .andExpect(status().isForbidden());

        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/recall"), hospitalManagerToken(OWNER_HOSPITAL), recall)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recallId").value("REC-000001"))
                .andExpect(jsonPath("$.rentalId").value(ACTIVE_RENTAL))
                .andExpect(jsonPath("$.returnId").value("RET-000001"));

        assertThat(requestRepository.findById("RR-000101").orElseThrow().getStatus())
                .isEqualTo(RentalRequestStatus.RECALLED);
        verify(logisticsServiceClient).createJob(argThat(job ->
                job.getJobType() == LogisticsJobType.RETURN_PICKUP && job.getPriority() == LogisticsJobPriority.URGENT));
        verify(orgServiceClient).createNotification(argThat(notification ->
                DEMO_RENTER.equals(notification.getTargetUserId()) && notification.getTargetHospitalId() == null));
    }

    @Test
    void confirmReceiptOpensChecksAndCompletionWaitsUntilTheAssetIsReady() throws Exception {
        String returnId = bringTheRentalBackToTheHospital();

        perform(post("/api/rental/returns/" + returnId + "/confirm-receipt"), hospitalManagerToken("HOSP-001"),
                new ConfirmReceiptRequest(ReturnCondition.GOOD, null))
                .andExpect(status().isForbidden());
        perform(post("/api/rental/returns/" + returnId + "/confirm-receipt"), hospitalManagerToken(OWNER_HOSPITAL),
                new ConfirmReceiptRequest(ReturnCondition.GOOD, "Looks fine"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_CHECKS"))
                .andExpect(jsonPath("$.postReturnTicketId").value("MT-TEST"))
                .andExpect(jsonPath("$.postReturnSanitizationId").value("SR-TEST"));
        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getStatus())
                .isEqualTo(RentalStatus.RETURNED_PENDING_CHECKS);
        verify(maintenanceServiceClient).createPostReturnChecks(argThat(request ->
                ACTIVE_RENTAL_ASSET.equals(request.getAssetId()) && ACTIVE_RENTAL.equals(request.getRentalId())));
        verify(inventoryServiceClient).changeRentalStatus(eq(ACTIVE_RENTAL_ASSET), argThat(request ->
                request.getAction() == RentalStatusAction.MARK_RETURNED && "GOOD".equals(request.getCondition())));

        // Still in checks: the manual button is refused, the automatic hook does nothing.
        when(inventoryServiceClient.getRentalPoolAsset(ACTIVE_RENTAL_ASSET)).thenReturn(assetInChecks());
        perform(post("/api/rental/returns/" + returnId + "/complete"), hospitalManagerToken(OWNER_HOSPITAL), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("The equipment is not ready yet")));
        perform(post("/api/rental/internal/assets/" + ACTIVE_RENTAL_ASSET + "/ready"), maintenanceToken(), null)
                .andExpect(status().isNoContent());
        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getStatus())
                .isEqualTo(RentalStatus.RETURNED_PENDING_CHECKS);

        // Certified and sanitized: the hook finishes the return.
        when(inventoryServiceClient.getRentalPoolAsset(ACTIVE_RENTAL_ASSET)).thenReturn(readyAsset());
        perform(post("/api/rental/internal/assets/" + ACTIVE_RENTAL_ASSET + "/ready"), sanitizationToken(), null)
                .andExpect(status().isNoContent());
        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getStatus()).isEqualTo(RentalStatus.RETURNED);
        assertThat(catalogItemRepository.findById(ACTIVE_RENTAL_ITEM).orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.AVAILABLE);
    }

    @Test
    void confirmReceiptIsRolledBackWhenMaintenanceIsDown() throws Exception {
        String returnId = bringTheRentalBackToTheHospital();
        when(maintenanceServiceClient.createPostReturnChecks(any())).thenThrow(new RuntimeException("Connection refused"));

        perform(post("/api/rental/returns/" + returnId + "/confirm-receipt"), hospitalManagerToken(OWNER_HOSPITAL),
                new ConfirmReceiptRequest(ReturnCondition.GOOD, null))
                .andExpect(status().isServiceUnavailable());
        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getStatus())
                .isEqualTo(RentalStatus.RETURNED_TO_HOSPITAL);
        verify(inventoryServiceClient, never()).changeRentalStatus(eq(ACTIVE_RENTAL_ASSET), argThat(request ->
                request.getAction() == RentalStatusAction.MARK_RETURNED));
    }

    // ---------- helpers ----------

    /** Renter asks for the return, Logistics picks it up and delivers it to the hospital. Returns the return id. */
    private String bringTheRentalBackToTheHospital() throws Exception {
        perform(post("/api/rental/rentals/" + ACTIVE_RENTAL + "/return"), renterToken(DEMO_RENTER), null)
                .andExpect(status().isCreated());
        String returnId = "RET-000001";
        perform(post("/api/rental/internal/rentals/" + ACTIVE_RENTAL + "/dispatched"), logisticsToken(),
                new RentalCallbackRequest(returnId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURN_IN_TRANSIT"));
        perform(post("/api/rental/internal/returns/" + returnId + "/arrived"), logisticsToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED_TO_HOSPITAL"));
        return returnId;
    }

    private RentalAssetView assetInChecks() {
        RentalAssetView asset = readyAsset();
        asset.setOperationalStatus("MAINTENANCE");
        asset.setMaintenanceBlocked(true);
        asset.setSanitizationStatus("PENDING_SANITIZATION");
        return asset;
    }

    private RentalAssetView readyAsset() {
        return RentalAssetView.builder()
                .assetId(ACTIVE_RENTAL_ASSET).modelName("Patient Monitor").serialNumber("SN-2026-0722")
                .hospitalId(OWNER_HOSPITAL).operationalStatus("AVAILABLE").maintenanceBlocked(false)
                .sanitizationStatus("CERTIFIED_CLEAN").condition("GOOD").build();
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        request.header(AUTHORIZATION, token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        }
        return mockMvc.perform(request);
    }

    private String renterToken(String renterId) {
        return bearer(new AuthenticatedUser(renterId, RoleConstants.EXTERNAL_RENTER, null, "Test Renter"));
    }

    private String hospitalManagerToken(String hospitalId) {
        return bearer(new AuthenticatedUser("EMP-005", RoleConstants.HOSPITAL_MANAGER, hospitalId, "Test Manager"));
    }

    private String logisticsToken() {
        return bearer(new AuthenticatedUser("EMP-009", RoleConstants.LOGISTICS, null, "Test Logistics"));
    }

    private String maintenanceToken() {
        return bearer(new AuthenticatedUser("EMP-006", RoleConstants.MAINTENANCE, null, "Test Maintenance"));
    }

    private String sanitizationToken() {
        return bearer(new AuthenticatedUser("EMP-008", RoleConstants.SANITIZATION, null, "Test Sanitization"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
