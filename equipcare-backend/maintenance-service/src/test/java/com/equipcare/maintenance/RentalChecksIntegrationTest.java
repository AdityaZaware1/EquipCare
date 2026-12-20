package com.equipcare.maintenance;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.maintenance.client.InventoryServiceClient;
import com.equipcare.maintenance.client.OrgServiceClient;
import com.equipcare.maintenance.client.RentalServiceClient;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.CreateSanitizationRequestRequest;
import com.equipcare.maintenance.dto.CreateTicketRequest;
import com.equipcare.maintenance.dto.PostReturnRequest;
import com.equipcare.maintenance.dto.RentalPoolAssetSummary;
import com.equipcare.maintenance.dto.RentalSummary;
import com.equipcare.maintenance.entity.MaintenanceTicket;
import com.equipcare.maintenance.entity.SanitizationRequest;
import com.equipcare.maintenance.enums.SanitizationSource;
import com.equipcare.maintenance.enums.TicketSource;
import com.equipcare.maintenance.repository.MaintenanceTicketRepository;
import com.equipcare.maintenance.repository.SanitizationRequestRepository;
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

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 6 additions of maintenance-service: renters raising tickets / sanitization requests for their own
 * ACTIVE rental, and the post-return checks opened for rental-service. Other services are Mockito mocks.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class RentalChecksIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String DEMO_RENTER = "EXT-DEMO-01";
    private static final String RENTED_ASSET = "EQ-MON-000107";
    private static final String RENTAL_ID = "RNT-000101";
    private static final String OWNER_HOSPITAL = "HOSP-002";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MaintenanceTicketRepository ticketRepository;

    @Autowired
    private SanitizationRequestRepository sanitizationRequestRepository;

    @MockitoBean
    private InventoryServiceClient inventoryServiceClient;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private RentalServiceClient rentalServiceClient;

    @BeforeEach
    void mockOtherServices() {
        when(rentalServiceClient.listRentals("ACTIVE")).thenReturn(List.of(
                new RentalSummary(RENTAL_ID, RENTED_ASSET, OWNER_HOSPITAL, DEMO_RENTER, "ACTIVE")));
        when(inventoryServiceClient.getRentalPoolAsset(RENTED_ASSET)).thenReturn(
                new RentalPoolAssetSummary(RENTED_ASSET, "Patient Monitor", "SN-2026-0722", OWNER_HOSPITAL, "RENTED"));
        when(inventoryServiceClient.getAsset(RENTED_ASSET)).thenReturn(new AssetSummary(RENTED_ASSET,
                "Patient Monitor", "SN-2026-0722", OWNER_HOSPITAL, "IN_TRANSIT", "GOOD", LocalDate.of(2027, 5, 12)));
    }

    @Test
    void renterRaisesTicketForOwnActiveRentalAndSeesOnlyOwnTickets() throws Exception {
        CreateTicketRequest body = CreateTicketRequest.builder()
                .assetId(RENTED_ASSET).issue("Screen flickers").rentalId(RENTAL_ID).build();

        perform(post("/api/maintenance/tickets"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("RENTER"))
                .andExpect(jsonPath("$.rentalId").value(RENTAL_ID))
                .andExpect(jsonPath("$.raisedByRole").value(RoleConstants.EXTERNAL_RENTER))
                .andExpect(jsonPath("$.hospitalId").value(OWNER_HOSPITAL));
        // The device is RENTED: a renter's ticket does not change its readiness.
        verify(inventoryServiceClient, never()).updateReadiness(anyString(), any());

        mockMvc.perform(get("/api/maintenance/tickets").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/maintenance/tickets").header(AUTHORIZATION, renterToken("EXT-DEMO-02")))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void renterCannotReportEquipmentOutsideOwnActiveRental() throws Exception {
        CreateTicketRequest body = CreateTicketRequest.builder().assetId("EQ-VNT-000003").issue("Broken").build();
        perform(post("/api/maintenance/tickets"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only report equipment of your own active rental"));
    }

    @Test
    void renterRequestFailsWith503WhenRentalServiceIsDown() throws Exception {
        when(rentalServiceClient.listRentals("ACTIVE")).thenThrow(new RuntimeException("Connection refused"));
        CreateTicketRequest body = CreateTicketRequest.builder().assetId(RENTED_ASSET).issue("Broken").build();
        perform(post("/api/maintenance/tickets"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void renterSanitizationRequestIsListedOnlyForThatRenter() throws Exception {
        CreateSanitizationRequestRequest body = CreateSanitizationRequestRequest.builder()
                .assetId(RENTED_ASSET).reason("Spill on the device").rentalId(RENTAL_ID).build();
        perform(post("/api/maintenance/sanitization/requests"), renterToken(DEMO_RENTER), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("RENTER"))
                .andExpect(jsonPath("$.rentalId").value(RENTAL_ID));

        mockMvc.perform(get("/api/maintenance/sanitization/requests").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void postReturnOpensTicketAndSanitizationRequestOnlyOnce() throws Exception {
        PostReturnRequest body = PostReturnRequest.builder().assetId(RENTED_ASSET).hospitalId(OWNER_HOSPITAL)
                .rentalId(RENTAL_ID).condition("GOOD").notes("Minor scratches").build();

        perform(post("/api/maintenance/internal/post-return"), hospitalManagerToken("HOSP-001"), body)
                .andExpect(status().isForbidden());

        ResultActions first = perform(post("/api/maintenance/internal/post-return"), hospitalManagerToken(OWNER_HOSPITAL), body)
                .andExpect(status().isOk());
        String ticketId = JsonPath.read(first.andReturn().getResponse().getContentAsString(), "$.ticketId");
        String requestId = JsonPath.read(first.andReturn().getResponse().getContentAsString(), "$.sanitizationRequestId");

        MaintenanceTicket ticket = ticketRepository.findById(ticketId).orElseThrow();
        assertThat(ticket.getSource()).isEqualTo(TicketSource.POST_RETURN);
        assertThat(ticket.getRentalId()).isEqualTo(RENTAL_ID);
        SanitizationRequest request = sanitizationRequestRepository.findById(requestId).orElseThrow();
        assertThat(request.getSource()).isEqualTo(SanitizationSource.POST_RETURN);
        assertThat(request.getRentalId()).isEqualTo(RENTAL_ID);

        // A retry (rental-service failed later) returns the same two ids.
        perform(post("/api/maintenance/internal/post-return"), hospitalManagerToken(OWNER_HOSPITAL), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(ticketId))
                .andExpect(jsonPath("$.sanitizationRequestId").value(requestId));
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

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
