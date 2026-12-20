package com.equipcare.maintenance;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.common.security.SystemTokenProvider;
import com.equipcare.maintenance.client.InventoryServiceClient;
import com.equipcare.maintenance.client.OrgServiceClient;
import com.equipcare.maintenance.client.RentalServiceClient;
import com.equipcare.maintenance.dto.AutoTicketItem;
import com.equipcare.maintenance.dto.AutoTicketsRequest;
import com.equipcare.maintenance.dto.NotificationRequest;
import com.equipcare.maintenance.entity.MaintenanceTicket;
import com.equipcare.maintenance.enums.AutoTicketKind;
import com.equipcare.maintenance.enums.TicketSource;
import com.equipcare.maintenance.repository.MaintenanceTicketRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.RefreshMode;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 7: POST /api/maintenance/internal/auto-tickets, called by inventory-service's ASSET_SCHEDULE_CHECK job
 * with the SYSTEM token. inventory, org and rental services are Mockito mocks.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class AutoTicketIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String ASSET = "EQ-TEST-900001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private SystemTokenProvider systemTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MaintenanceTicketRepository ticketRepository;

    @MockitoBean
    private InventoryServiceClient inventoryServiceClient;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private RentalServiceClient rentalServiceClient;

    @Test
    void systemTokenCreatesTicketsOnceAndSendsOneNotification() throws Exception {
        AutoTicketsRequest body = new AutoTicketsRequest(List.of(
                item(AutoTicketKind.PREVENTIVE_MAINTENANCE),
                item(AutoTicketKind.CALIBRATION)));

        String systemToken = "Bearer " + systemTokenProvider.createSystemToken();
        callAutoTickets(systemToken, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdTicketIds.length()").value(1))
                .andExpect(jsonPath("$.skipped.length()").value(1))
                .andExpect(jsonPath("$.skipped[0].assetId").value(ASSET));

        String ticketId = ticketRepository.findAll().stream()
                .filter(ticket -> ASSET.equals(ticket.getAssetId())).findFirst().orElseThrow().getTicketId();
        MaintenanceTicket ticket = ticketRepository.findById(ticketId).orElseThrow();
        assertThat(ticket.getSource()).isEqualTo(TicketSource.AUTO_SCHEDULER);
        assertThat(ticket.getRaisedByUserId()).isEqualTo("SYSTEM-SCHEDULER");
        assertThat(ticket.getRaisedByRole()).isEqualTo(RoleConstants.SYSTEM);
        assertThat(ticket.getIssue()).startsWith("Scheduled preventive maintenance due");

        // Second call: the asset already has an open ticket, so nothing new is created.
        callAutoTickets(systemToken, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdTicketIds.length()").value(0))
                .andExpect(jsonPath("$.skipped.length()").value(2));

        ArgumentCaptor<NotificationRequest> captor = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(orgServiceClient, times(1)).createNotification(captor.capture());
        assertThat(captor.getValue().getTargetRoles()).containsExactly(RoleConstants.MAINTENANCE);
        assertThat(captor.getValue().getLinkPath()).isEqualTo("/maintenance/queue");
    }

    @Test
    void hospitalManagerMayNotCreateAutoTickets() throws Exception {
        String token = "Bearer " + jwtService.createToken(
                new AuthenticatedUser("EMP-004", RoleConstants.HOSPITAL_MANAGER, "HOSP-001", "Test Manager"));
        callAutoTickets(token, new AutoTicketsRequest(List.of(item(AutoTicketKind.CALIBRATION))))
                .andExpect(status().isForbidden());
    }

    private AutoTicketItem item(AutoTicketKind kind) {
        return AutoTicketItem.builder()
                .assetId(ASSET)
                .hospitalId("HOSP-001")
                .jobKind(kind)
                .dueDate(LocalDate.of(2026, 12, 18))
                .reason("Due on 2026-12-18")
                .equipmentName("Test Ventilator")
                .build();
    }

    private ResultActions callAutoTickets(String token, AutoTicketsRequest body) throws Exception {
        return mockMvc.perform(post("/api/maintenance/internal/auto-tickets")
                .header(AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }
}
