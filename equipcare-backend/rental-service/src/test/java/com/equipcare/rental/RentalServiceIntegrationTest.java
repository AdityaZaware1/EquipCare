package com.equipcare.rental;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.rental.client.InventoryServiceClient;
import com.equipcare.rental.client.LogisticsServiceClient;
import com.equipcare.rental.client.MaintenanceServiceClient;
import com.equipcare.rental.client.OrgServiceClient;
import com.equipcare.rental.dto.AddToCartRequest;
import com.equipcare.rental.dto.AssetStatusSummary;
import com.equipcare.rental.dto.CreateCatalogItemRequest;
import com.equipcare.rental.dto.CreateRentalRequestRequest;
import com.equipcare.rental.dto.HospitalSummary;
import com.equipcare.rental.dto.LogisticsJobSummary;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.RentalDecisionRequest;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.LogisticsJobType;
import com.equipcare.rental.enums.RentalCategory;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.RentalStatusAction;
import com.equipcare.rental.repository.CartItemRepository;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.RentalRequestRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.RefreshMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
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
 * Integration tests for rental-service: real temporary PostgreSQL (Flyway tables + demo data),
 * inventory-service and org-service replaced by Mockito mocks. The database is reset before every test.
 *
 * Demo data (V1_1 seed): RC-000001 ... RC-000008. RC-000003 (HOSP-001) is RESERVED by the PENDING request
 * RR-000001 of EXT-DEMO-01. RC-000006 (HOSP-001, Infusion Pump, 850/day, min 2 days) is in EXT-DEMO-01's cart.
 * RC-000001 (MRI, HOSP-001) needs at least 3 days.
 * Phase 6 seed (V2_1): RR-000101 / RNT-000101 of EXT-DEMO-01 is ACTIVE (RC-000007, HOSP-002), so new ids continue at 102.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class RentalServiceIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String DEMO_RENTER = "EXT-DEMO-01";
    private static final String INFUSION_PUMP_ITEM = "RC-000006";
    private static final String INFUSION_PUMP_ASSET = "EQ-INF-000106";
    private static final String RESERVED_ECG_ITEM = "RC-000003";
    private static final String RESERVED_ECG_ASSET = "EQ-DGN-000103";
    private static final String PENDING_REQUEST = "RR-000001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CatalogItemRepository catalogItemRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private RentalRequestRepository requestRepository;

    @Autowired
    private RentalRepository rentalRepository;

    @MockitoBean
    private InventoryServiceClient inventoryServiceClient;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private LogisticsServiceClient logisticsServiceClient;

    @MockitoBean
    private MaintenanceServiceClient maintenanceServiceClient;

    @Value("${app.time-zone}")
    private String timeZone;

    /** "Inventory" has the 8 seeded rental assets, all ready except the reserved ECG machine. */
    @BeforeEach
    void mockOtherServices() {
        List<RentalAssetView> rentalPool = new ArrayList<>();
        for (String assetId : List.of("EQ-DGN-000101", "EQ-RSP-000102", "EQ-MOB-000104", "EQ-PCR-000105",
                INFUSION_PUMP_ASSET, "EQ-MON-000107", "EQ-RSP-000108")) {
            RentalAssetView asset = readyAsset(assetId, "HOSP-001");
            rentalPool.add(asset);
            when(inventoryServiceClient.getRentalPoolAsset(assetId)).thenReturn(asset);
        }
        RentalAssetView reservedEcg = readyAsset(RESERVED_ECG_ASSET, "HOSP-001");
        reservedEcg.setOperationalStatus("RESERVED");
        rentalPool.add(reservedEcg);
        when(inventoryServiceClient.getRentalPoolAsset(RESERVED_ECG_ASSET)).thenReturn(reservedEcg);
        when(inventoryServiceClient.listRentalPoolAssets(any())).thenReturn(rentalPool);
        when(inventoryServiceClient.changeRentalStatus(anyString(), any()))
                .thenReturn(new AssetStatusSummary("any", "RESERVED"));
        when(logisticsServiceClient.createJob(any())).thenReturn(new LogisticsJobSummary("LJ-TEST", "PENDING"));
        when(orgServiceClient.listHospitals()).thenReturn(List.of(
                new HospitalSummary("HOSP-001", "Metro Care General Hospital", "MCGH", "ACTIVE"),
                new HospitalSummary("HOSP-002", "St. Jude Surgical & Trauma Center", "SJSTC", "ACTIVE")));
    }

    // ---------- catalog ----------

    @Test
    void renterSeesCatalogWithBookableFlagsAndCartMarker() throws Exception {
        mockMvc.perform(get("/api/rental/catalog").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[2].catalogItemId").value(RESERVED_ECG_ITEM))
                .andExpect(jsonPath("$[2].bookable").value(false))
                .andExpect(jsonPath("$[2].notBookableReasons[0]").value("Currently RESERVED"))
                .andExpect(jsonPath("$[5].catalogItemId").value(INFUSION_PUMP_ITEM))
                .andExpect(jsonPath("$[5].bookable").value(true))
                .andExpect(jsonPath("$[5].inCart").value(true))
                .andExpect(jsonPath("$[5].hospitalName").value("Metro Care General Hospital"))
                .andExpect(jsonPath("$[5].modelName").value("Test Equipment"));

        mockMvc.perform(get("/api/rental/catalog?bookableOnly=true&category=DIAGNOSTIC")
                        .header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/rental/catalog?bookableOnly=false&hospitalId=HOSP-002")
                        .header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void catalogStillOpensWhenInventoryIsDown() throws Exception {
        when(inventoryServiceClient.listRentalPoolAssets(any())).thenThrow(new RuntimeException("Connection refused"));

        mockMvc.perform(get("/api/rental/catalog").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookable").value(false))
                .andExpect(jsonPath("$[0].notBookableReasons", hasItem("Readiness check unavailable")));
    }

    @Test
    void renterDoesNotSeeUnpublishedItem() throws Exception {
        perform(post("/api/rental/catalog/RC-000001/unpublish"), hospitalManagerToken("HOSP-001"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(false));

        mockMvc.perform(get("/api/rental/catalog/RC-000001").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/rental/catalog").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(jsonPath("$[*].catalogItemId", not(hasItem("RC-000001"))));
    }

    @Test
    void unpublishIsRefusedWhileReserved() throws Exception {
        perform(post("/api/rental/catalog/" + RESERVED_ECG_ITEM + "/unpublish"), hospitalManagerToken("HOSP-001"), null)
                .andExpect(status().isBadRequest());
    }

    @Test
    void hospitalManagerListsOwnRentalPoolAssetUnpublished() throws Exception {
        when(inventoryServiceClient.getRentalPoolAsset("EQ-VNT-000099")).thenReturn(readyAsset("EQ-VNT-000099", "HOSP-001"));
        CreateCatalogItemRequest body = CreateCatalogItemRequest.builder()
                .assetId("EQ-VNT-000099").rentalCategory(RentalCategory.RESPIRATORY).displayName("Transport Ventilator")
                .dailyRate(new BigDecimal("2500")).securityDeposit(new BigDecimal("10000")).minRentalDays(2).build();

        perform(post("/api/rental/catalog"), hospitalManagerToken("HOSP-001"), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.catalogItemId").value("RC-000009"))
                .andExpect(jsonPath("$.hospitalId").value("HOSP-001"))
                .andExpect(jsonPath("$.published").value(false))
                .andExpect(jsonPath("$.catalogStatus").value("AVAILABLE"))
                .andExpect(jsonPath("$.deliveryAvailable").value(true));

        perform(post("/api/rental/catalog"), hospitalManagerToken("HOSP-001"), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Asset EQ-VNT-000099 is already listed in the catalog"));

        perform(post("/api/rental/catalog/RC-000009/publish"), hospitalManagerToken("HOSP-001"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true))
                // The mocked rental-pool list does not contain EQ-VNT-000099, so it is not bookable.
                .andExpect(jsonPath("$.notBookableReasons[0]").value("Equipment is no longer in the rental pool"));
    }

    @Test
    void hospitalManagerCannotListAssetOfAnotherHospital() throws Exception {
        when(inventoryServiceClient.getRentalPoolAsset("EQ-VNT-000099")).thenReturn(readyAsset("EQ-VNT-000099", "HOSP-001"));
        CreateCatalogItemRequest body = CreateCatalogItemRequest.builder()
                .assetId("EQ-VNT-000099").rentalCategory(RentalCategory.RESPIRATORY).displayName("Ventilator")
                .dailyRate(new BigDecimal("2500")).securityDeposit(BigDecimal.ZERO).minRentalDays(1).build();

        perform(post("/api/rental/catalog"), hospitalManagerToken("HOSP-002"), body)
                .andExpect(status().isForbidden());
    }

    @Test
    void publishableAssetsExcludeListedOnes() throws Exception {
        when(inventoryServiceClient.listRentalPoolAssets(eq("HOSP-001"))).thenReturn(List.of(
                readyAsset(INFUSION_PUMP_ASSET, "HOSP-001"), readyAsset("EQ-VNT-000099", "HOSP-001")));

        mockMvc.perform(get("/api/rental/catalog/publishable-assets").header(AUTHORIZATION, hospitalManagerToken("HOSP-001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].assetId").value("EQ-VNT-000099"));
    }

    // ---------- cart ----------

    @Test
    void addingTheSameItemTwiceIsRefused() throws Exception {
        perform(post("/api/rental/cart"), renterToken(DEMO_RENTER), new AddToCartRequest(INFUSION_PUMP_ITEM))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Already in cart"));

        perform(post("/api/rental/cart"), renterToken(DEMO_RENTER), new AddToCartRequest("RC-000001"))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/rental/cart").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(jsonPath("$.length()").value(2));
    }

    // ---------- submit ----------

    @Test
    void submitReservesItemRemovesItFromCartAndComputesCost() throws Exception {
        CreateRentalRequestRequest body = requestBody(INFUSION_PUMP_ITEM, today().plusDays(2), today().plusDays(4));

        perform(post("/api/rental/requests"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value("RR-000102"))
                .andExpect(jsonPath("$.contractNo").value("CNT-000102"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.durationDays").value(3))
                .andExpect(jsonPath("$.rentalCost").value(2550.0))
                .andExpect(jsonPath("$.securityDeposit").value(4000.0))
                .andExpect(jsonPath("$.renterName").value("Test Renter"))
                .andExpect(jsonPath("$.displayName").value("Infusion Pump"))
                .andExpect(jsonPath("$.hospitalName").value("Metro Care General Hospital"));

        assertThat(catalogItemRepository.findById(INFUSION_PUMP_ITEM).orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.RESERVED);
        assertThat(cartItemRepository.existsByUserIdAndCatalogItemId(DEMO_RENTER, INFUSION_PUMP_ITEM)).isFalse();
        verify(inventoryServiceClient).changeRentalStatus(eq(INFUSION_PUMP_ASSET), argThat(request ->
                request.getAction() == RentalStatusAction.RESERVE && "RR-000102".equals(request.getReferenceId())));
        verify(orgServiceClient).createNotification(argThat(notification ->
                "HOSP-001".equals(notification.getTargetHospitalId())
                        && notification.getTargetRoles().contains(RoleConstants.HOSPITAL_MANAGER)));
    }

    @Test
    void submitBelowMinimumDaysReturns400() throws Exception {
        CreateRentalRequestRequest body = requestBody("RC-000001", today().plusDays(1), today().plusDays(2));

        perform(post("/api/rental/requests"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Minimum rental period for this equipment is 3 day(s)"));
        verify(inventoryServiceClient, never()).changeRentalStatus(anyString(), any());
    }

    @Test
    void submitWithoutDeliveryAddressReturns400WhenDeliveryIsOffered() throws Exception {
        CreateRentalRequestRequest body = requestBody(INFUSION_PUMP_ITEM, today().plusDays(1), today().plusDays(2));
        body.setDeliveryAddress(null);

        perform(post("/api/rental/requests"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Please enter the delivery address"));
    }

    @Test
    void secondRenterCannotBookReservedItem() throws Exception {
        CreateRentalRequestRequest body = requestBody(RESERVED_ECG_ITEM, today().plusDays(1), today().plusDays(2));

        perform(post("/api/rental/requests"), renterToken("EXT-DEMO-02"), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("This equipment cannot be booked: Currently RESERVED")));
        assertThat(requestRepository.count()).isEqualTo(3);
    }

    @Test
    void inventoryRefusalRollsBackTheRequest() throws Exception {
        byte[] errorBody = "{\"message\":\"Asset EQ-INF-000106 is not ready for rental: it is not certified clean\"}"
                .getBytes(StandardCharsets.UTF_8);
        Request feignRequest = Request.create(Request.HttpMethod.POST, "http://inventory", new HashMap<>(), null,
                StandardCharsets.UTF_8, null);
        when(inventoryServiceClient.changeRentalStatus(anyString(), any()))
                .thenThrow(new FeignException.BadRequest("Bad Request", feignRequest, errorBody, new HashMap<>()));
        CreateRentalRequestRequest body = requestBody(INFUSION_PUMP_ITEM, today().plusDays(1), today().plusDays(2));

        perform(post("/api/rental/requests"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Asset EQ-INF-000106 is not ready for rental: it is not certified clean"));

        assertThat(requestRepository.count()).isEqualTo(3);
        assertThat(catalogItemRepository.findById(INFUSION_PUMP_ITEM).orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.AVAILABLE);
        assertThat(cartItemRepository.existsByUserIdAndCatalogItemId(DEMO_RENTER, INFUSION_PUMP_ITEM)).isTrue();
    }

    @Test
    void inventoryDownDuringSubmitReturns503() throws Exception {
        when(inventoryServiceClient.getRentalPoolAsset(INFUSION_PUMP_ASSET)).thenThrow(new RuntimeException("Connection refused"));
        CreateRentalRequestRequest body = requestBody(INFUSION_PUMP_ITEM, today().plusDays(1), today().plusDays(2));

        perform(post("/api/rental/requests"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isServiceUnavailable());
        assertThat(requestRepository.count()).isEqualTo(3);
    }

    // ---------- cancel ----------

    @Test
    void cancelReleasesTheItem() throws Exception {
        perform(post("/api/rental/requests/" + PENDING_REQUEST + "/cancel"), renterToken("EXT-DEMO-02"), null)
                .andExpect(status().isForbidden());

        Map<String, String> reason = new HashMap<>();
        reason.put("reason", null);
        perform(post("/api/rental/requests/" + PENDING_REQUEST + "/cancel"), renterToken(DEMO_RENTER), reason)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(catalogItemRepository.findById(RESERVED_ECG_ITEM).orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.AVAILABLE);
        verify(inventoryServiceClient).changeRentalStatus(eq(RESERVED_ECG_ASSET), argThat(request ->
                request.getAction() == RentalStatusAction.RELEASE));

        perform(post("/api/rental/requests/" + PENDING_REQUEST + "/cancel"), renterToken(DEMO_RENTER), null)
                .andExpect(status().isBadRequest());
    }

    // ---------- decision ----------

    @Test
    void hospitalManagerOfAnotherHospitalCannotDecide() throws Exception {
        perform(post("/api/rental/requests/" + PENDING_REQUEST + "/decision"), hospitalManagerToken("HOSP-002"),
                new RentalDecisionRequest(true, null))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/rental/requests/" + PENDING_REQUEST).header(AUTHORIZATION, hospitalManagerToken("HOSP-002")))
                .andExpect(status().isForbidden());
    }

    @Test
    void approveCreatesRentalAwaitingDispatch() throws Exception {
        perform(post("/api/rental/requests/" + PENDING_REQUEST + "/decision"), hospitalManagerToken("HOSP-001"),
                new RentalDecisionRequest(true, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decidedBy").value("EMP-004"))
                .andExpect(jsonPath("$.rentalId").value("RNT-000102"));

        Rental rental = rentalRepository.findByRequestId(PENDING_REQUEST).orElseThrow();
        assertThat(rental.getStatus()).isEqualTo(RentalStatus.AWAITING_DISPATCH);
        assertThat(rental.getContractNo()).isEqualTo("CNT-000001");
        assertThat(rental.getDeliveryJobId()).isEqualTo("LJ-TEST");
        assertThat(rental.getTotalCost()).isEqualByComparingTo("6000");
        assertThat(catalogItemRepository.findById(RESERVED_ECG_ITEM).orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.RESERVED);
        verify(inventoryServiceClient, never()).changeRentalStatus(anyString(), any());
        // Renter: by user id, no hospital. Phase 6: logistics-service gets the delivery job (and notifies Logistics).
        verify(orgServiceClient).createNotification(argThat(notification ->
                DEMO_RENTER.equals(notification.getTargetUserId()) && notification.getTargetHospitalId() == null));
        verify(logisticsServiceClient).createJob(argThat(job ->
                job.getJobType() == LogisticsJobType.RENTAL_DELIVERY && "RNT-000102".equals(job.getRentalId())
                        && DEMO_RENTER.equals(job.getReceiverUserId())));

        mockMvc.perform(get("/api/rental/rentals").header(AUTHORIZATION, logisticsToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rentalId").value("RNT-000102"))
                .andExpect(jsonPath("$[0].status").value("AWAITING_DISPATCH"));
        mockMvc.perform(get("/api/rental/dashboard/renter-summary").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(jsonPath("$.approvedRequests").value(2))
                .andExpect(jsonPath("$.activeRentals").value(1))
                .andExpect(jsonPath("$.cartCount").value(1))
                .andExpect(jsonPath("$.recentRequests[0].contractNo").exists());
    }

    @Test
    void rejectNeedsNotesAndReleasesTheItem() throws Exception {
        perform(post("/api/rental/requests/" + PENDING_REQUEST + "/decision"), hospitalManagerToken("HOSP-001"),
                new RentalDecisionRequest(false, " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Please enter a reason for the rejection"));

        perform(post("/api/rental/requests/" + PENDING_REQUEST + "/decision"), hospitalManagerToken("HOSP-001"),
                new RentalDecisionRequest(false, "Needed internally"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        assertThat(catalogItemRepository.findById(RESERVED_ECG_ITEM).orElseThrow().getCatalogStatus())
                .isEqualTo(CatalogStatus.AVAILABLE);
        verify(inventoryServiceClient).changeRentalStatus(eq(RESERVED_ECG_ASSET), argThat(request ->
                request.getAction() == RentalStatusAction.RELEASE));
        verify(orgServiceClient).createNotification(argThat(notification ->
                DEMO_RENTER.equals(notification.getTargetUserId())));
    }

    // ---------- lists and dashboards ----------

    @Test
    void renterSeesOnlyOwnRequestsAndHospitalSummaryCounts() throws Exception {
        mockMvc.perform(get("/api/rental/requests").header(AUTHORIZATION, renterToken("EXT-DEMO-02")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/rental/requests?status=PENDING").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].requestId").value(PENDING_REQUEST));

        mockMvc.perform(get("/api/rental/dashboard/hospital-summary").header(AUTHORIZATION, hospitalManagerToken("HOSP-001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.catalogItems").value(3))
                .andExpect(jsonPath("$.publishedItems").value(3))
                .andExpect(jsonPath("$.bookableItems").value(2))
                .andExpect(jsonPath("$.reservedItems").value(1))
                .andExpect(jsonPath("$.pendingRequests").value(1))
                .andExpect(jsonPath("$.awaitingDispatch").value(0));
    }

    // ---------- helpers ----------

    private CreateRentalRequestRequest requestBody(String catalogItemId, LocalDate startDate, LocalDate endDate) {
        return CreateRentalRequestRequest.builder()
                .catalogItemId(catalogItemId).startDate(startDate).endDate(endDate)
                .facilityName("Horizon Partner Clinic").deliveryAddress("Flat 301, Green Heights, Pune")
                .notes("Test request").build();
    }

    private RentalAssetView readyAsset(String assetId, String hospitalId) {
        return RentalAssetView.builder()
                .assetId(assetId).modelName("Test Equipment").modelNumber("T-1").manufacturer("Test Maker")
                .serialNumber("SN-" + assetId).hospitalId(hospitalId).operationalStatus("AVAILABLE")
                .maintenanceBlocked(false).sanitizationStatus("CERTIFIED_CLEAN").condition("GOOD")
                .lastSanitizedDate(today().minusDays(3)).build();
    }

    private LocalDate today() {
        return LocalDate.now(ZoneId.of(timeZone));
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
        return bearer(new AuthenticatedUser("EMP-004", RoleConstants.HOSPITAL_MANAGER, hospitalId, "Test Manager"));
    }

    private String logisticsToken() {
        return bearer(new AuthenticatedUser("EMP-009", RoleConstants.LOGISTICS, null, "Test Logistics"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
