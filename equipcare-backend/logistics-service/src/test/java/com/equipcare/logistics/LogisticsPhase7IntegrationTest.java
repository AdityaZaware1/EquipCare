package com.equipcare.logistics;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.feign.AuthHeaderForwardingInterceptor;
import com.equipcare.common.security.JwtService;
import com.equipcare.common.security.SystemTokenProvider;
import com.equipcare.logistics.dto.CreateJobRequest;
import feign.RequestTemplate;
import com.equipcare.logistics.client.OrgServiceClient;
import com.equipcare.logistics.client.RentalServiceClient;
import com.equipcare.logistics.dto.CreateSupportTicketRequest;
import com.equipcare.logistics.dto.NotificationRequest;
import com.equipcare.logistics.dto.ResolveSupportTicketRequest;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.enums.JobPriority;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
import com.equipcare.logistics.enums.SupportCategory;
import com.equipcare.logistics.enums.SupportPriority;
import com.equipcare.logistics.enums.SupportSource;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import com.equipcare.logistics.repository.SupportTicketRepository;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 7 tests for logistics-service: the OVERDUE_DELIVERY_CHECK job (fixed clock: 2026-12-20 12:00),
 * support ticket permissions and the report numbers.
 *
 * Demo data: delivered DLV-000001 (dispatched 09:00, delivered 16:30 on 2026-12-15, 0 failed OTP tries),
 * tickets ST-000001 (OPEN, renter EXT-DEMO-01), ST-000002 (IN_PROGRESS), ST-000003 (RESOLVED).
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class LogisticsPhase7IntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String DEMO_RENTER = "EXT-DEMO-01";
    private static final String OTHER_RENTER = "EXT-OTHER-99";
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 20, 12, 0);

    /** Replaces the real clock: "now" is always 2026-12-20 12:00 in these tests. */
    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SystemTokenProvider systemTokenProvider;

    @Autowired
    private LogisticsJobRepository jobRepository;

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Autowired
    private SupportTicketRepository ticketRepository;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private RentalServiceClient rentalServiceClient;

    @Test
    void overdueDeliveryJobCreatesOneTicketAndIsSafeToRunTwice() throws Exception {
        // Late by 5 hours (more than the 4 configured) -> overdue. Late by 2 hours -> not yet.
        saveDelivery("LJ-000901", "DLV-000901", NOW.minusHours(5));
        saveDelivery("LJ-000902", "DLV-000902", NOW.minusHours(2));

        runJob("OVERDUE_DELIVERY_CHECK")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.triggerType").value("MANUAL"))
                .andExpect(jsonPath("$.triggeredBy").value("EMP-001"))
                .andExpect(jsonPath("$.itemsChecked").value(1))
                .andExpect(jsonPath("$.itemsChanged").value(1));
        assertThat(ticketRepository.existsByDeliveryIdAndSource("DLV-000901", SupportSource.SYSTEM)).isTrue();
        assertThat(ticketRepository.existsByDeliveryIdAndSource("DLV-000902", SupportSource.SYSTEM)).isFalse();

        runJob("OVERDUE_DELIVERY_CHECK")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsChanged").value(0));
        assertThat(ticketRepository.count()).isEqualTo(4);

        // The new ticket is announced to the Logistics team with a link to the ticket.
        assertThat(capturedNotifications()).anyMatch(notification ->
                notification.getTargetRoles().contains(RoleConstants.LOGISTICS)
                        && "/logistics/support?ticket=ST-000004".equals(notification.getLinkPath()));

        mockMvc.perform(get("/api/logistics/scheduler/runs").header(AUTHORIZATION, adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/logistics/scheduler/jobs").header(AUTHORIZATION, adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobName").value("OVERDUE_DELIVERY_CHECK"))
                .andExpect(jsonPath("$[0].lastRun.status").value("SUCCESS"));
    }

    @Test
    void systemTokenIsUsedWithoutAnIncomingRequestAndMayCreateJobs() throws Exception {
        // No HTTP request (like a scheduled job): the interceptor must add the system token.
        // (Spring's test support puts a mock request on the test thread, so we remove it first.)
        RequestContextHolder.resetRequestAttributes();
        RequestTemplate template = new RequestTemplate();
        new AuthHeaderForwardingInterceptor(systemTokenProvider).apply(template);
        String header = template.headers().get(AUTHORIZATION).iterator().next();
        AuthenticatedUser systemUser = jwtService.parseToken(header.substring("Bearer ".length()));
        assertThat(systemUser.getUserId()).isEqualTo("SYSTEM-SCHEDULER");
        assertThat(systemUser.getRoleId()).isEqualTo(RoleConstants.SYSTEM);
        assertThat(systemUser.getHospitalId()).isNull();

        // The automatic return of rental-service creates its pickup job with that token.
        CreateJobRequest pickup = CreateJobRequest.builder()
                .jobType(JobType.RETURN_PICKUP).priority(JobPriority.HIGH).rentalId("RNT-000101").returnId("RET-000901")
                .assetId("EQ-MON-000107").hospitalId("HOSP-002").renterId(DEMO_RENTER)
                .expectedDate(LocalDate.of(2026, 12, 20)).build();
        perform(post("/api/logistics/jobs"), header, pickup).andExpect(status().isCreated());
        // ... but it is not a login role: it cannot read the job queue.
        mockMvc.perform(get("/api/logistics/jobs").header(AUTHORIZATION, header)).andExpect(status().isForbidden());
    }

    @Test
    void schedulerEndpointsAreForTheAdminOnlyAndRejectUnknownJobs() throws Exception {
        runJob("NO_SUCH_JOB").andExpect(status().isBadRequest());
        perform(post("/api/logistics/scheduler/run"), logisticsToken(), Map.of("jobName", "OVERDUE_DELIVERY_CHECK"))
                .andExpect(status().isForbidden());
    }

    @Test
    void renterSeesOnlyOwnTicketsAndCannotChooseUrgent() throws Exception {
        mockMvc.perform(get("/api/logistics/support-tickets/ST-000001").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rentalId").value("RNT-000101"))
                .andExpect(jsonPath("$.canStart").value(false));
        mockMvc.perform(get("/api/logistics/support-tickets/ST-000001").header(AUTHORIZATION, renterToken(OTHER_RENTER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/logistics/support-tickets").header(AUTHORIZATION, renterToken(OTHER_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        perform(post("/api/logistics/support-tickets"), renterToken(DEMO_RENTER),
                ticketBody("DLV-000001", SupportPriority.URGENT))
                .andExpect(status().isBadRequest());
        perform(post("/api/logistics/support-tickets"), renterToken(OTHER_RENTER),
                ticketBody("DLV-000001", SupportPriority.HIGH))
                .andExpect(status().isForbidden());
        perform(post("/api/logistics/support-tickets"), renterToken(DEMO_RENTER), ticketBody(null, SupportPriority.HIGH))
                .andExpect(status().isBadRequest());
    }

    @Test
    void renterRaisesTicketAndLogisticsStartsAndResolvesIt() throws Exception {
        String body = perform(post("/api/logistics/support-tickets"), renterToken(DEMO_RENTER),
                ticketBody("DLV-000001", SupportPriority.HIGH))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").value("ST-000004"))
                .andExpect(jsonPath("$.source").value("RENTER"))
                .andExpect(jsonPath("$.rentalId").value("RNT-000101"))
                .andExpect(jsonPath("$.renterId").value(DEMO_RENTER))
                .andExpect(jsonPath("$.equipmentName").value("Patient Monitor"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("otp");

        perform(post("/api/logistics/support-tickets/ST-000004/start"), logisticsToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignedToUserId").value("EMP-009"));
        perform(post("/api/logistics/support-tickets/ST-000004/start"), logisticsToken(), null)
                .andExpect(status().isBadRequest());
        ResolveSupportTicketRequest resolve = new ResolveSupportTicketRequest();
        resolve.setResolutionNotes("Driver briefed");
        perform(post("/api/logistics/support-tickets/ST-000004/resolve"), renterToken(DEMO_RENTER), resolve)
                .andExpect(status().isForbidden());
        perform(post("/api/logistics/support-tickets/ST-000004/resolve"), logisticsToken(), resolve)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.canResolve").value(false));

        assertThat(capturedNotifications()).anyMatch(notification -> DEMO_RENTER.equals(notification.getTargetUserId())
                && "/renter/rentals/RNT-000101".equals(notification.getLinkPath()));
        mockMvc.perform(get("/api/logistics/support-tickets/summary").header(AUTHORIZATION, logisticsToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(1))
                .andExpect(jsonPath("$.inProgress").value(1))
                .andExpect(jsonPath("$.resolved").value(2))
                .andExpect(jsonPath("$.urgentOpen").value(0));
    }

    @Test
    void reportNumbersComeFromTheDatabase() throws Exception {
        saveDelivery("LJ-000901", "DLV-000901", NOW.plusHours(3));

        mockMvc.perform(get("/api/logistics/reports/summary?months=3").header(AUTHORIZATION, logisticsToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completionRate").value(50))
                .andExpect(jsonPath("$.completedHandovers").value(1))
                .andExpect(jsonPath("$.activeInTransit").value(1))
                .andExpect(jsonPath("$.averageDeliveryHours").value(7.5))
                .andExpect(jsonPath("$.otpFirstTrySuccessRate").value(100))
                .andExpect(jsonPath("$.openSupportTickets").value(2))
                .andExpect(jsonPath("$.monthlyTrend.length()").value(3))
                .andExpect(jsonPath("$.monthlyTrend[0].month").value("2026-10"))
                .andExpect(jsonPath("$.monthlyTrend[0].deliveries").value(0))
                .andExpect(jsonPath("$.monthlyTrend[2].label").value("Dec"))
                .andExpect(jsonPath("$.monthlyTrend[2].deliveries").value(1))
                .andExpect(jsonPath("$.stageDistribution[0].stage").value("PACKED"))
                .andExpect(jsonPath("$.stageDistribution[0].percent").value(50))
                .andExpect(jsonPath("$.driverPerformance[0].personnelId").value("DP-001"))
                .andExpect(jsonPath("$.driverPerformance[0].completed").value(1))
                .andExpect(jsonPath("$.driverPerformance[0].active").value(1));

        mockMvc.perform(get("/api/logistics/reports/summary?months=13").header(AUTHORIZATION, logisticsToken()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/logistics/reports/deliveries").header(AUTHORIZATION, adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].deliveryId").value("DLV-000001"))
                .andExpect(jsonPath("$[1].jobTypeLabel").value("Rental Delivery"))
                .andExpect(jsonPath("$[1].otpVerified").value(true));
        mockMvc.perform(get("/api/logistics/reports/summary").header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isForbidden());
    }

    /** A delivery job with a delivery in stage PACKED (driver DP-001), expected at the given time. */
    private void saveDelivery(String jobId, String deliveryId, LocalDateTime expectedArrivalAt) {
        LogisticsJob job = new LogisticsJob();
        job.setJobId(jobId);
        job.setJobType(JobType.RENTAL_DELIVERY);
        job.setPriority(JobPriority.HIGH);
        job.setStatus(JobStatus.ASSIGNED);
        job.setRentalId("RNT-" + jobId);
        job.setAssetId("EQ-TEST");
        job.setEquipmentName("Test Monitor");
        job.setHospitalId("HOSP-001");
        job.setRenterId(DEMO_RENTER);
        job.setReceiverUserId(DEMO_RENTER);
        job.setExpectedDate(LocalDate.of(2026, 12, 20));
        job.setCreatedAt(NOW.minusDays(1));
        job.setUpdatedAt(NOW.minusDays(1));
        jobRepository.save(job);

        Delivery delivery = new Delivery();
        delivery.setDeliveryId(deliveryId);
        delivery.setJobId(jobId);
        delivery.setPersonnelId("DP-001");
        delivery.setVehicleNumber("MH12AB1234");
        delivery.setStage(DeliveryStage.PACKED);
        delivery.setExpectedArrivalAt(expectedArrivalAt);
        delivery.setDispatchedAt(NOW.minusHours(8));
        delivery.setCreatedAt(NOW.minusHours(8));
        delivery.setUpdatedAt(NOW.minusHours(8));
        deliveryRepository.save(delivery);
    }

    private CreateSupportTicketRequest ticketBody(String deliveryId, SupportPriority priority) {
        CreateSupportTicketRequest request = new CreateSupportTicketRequest();
        request.setDeliveryId(deliveryId);
        request.setCategory(SupportCategory.OTP_ISSUE);
        request.setPriority(priority);
        request.setSubject("OTP did not arrive");
        request.setDescription("No SMS / notification with the OTP.");
        return request;
    }

    private ResultActions runJob(String jobName) throws Exception {
        return perform(post("/api/logistics/scheduler/run"), adminToken(), Map.of("jobName", jobName));
    }

    private List<NotificationRequest> capturedNotifications() {
        ArgumentCaptor<NotificationRequest> captor = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(orgServiceClient, atLeastOnce()).createNotification(captor.capture());
        return captor.getAllValues();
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

    private String logisticsToken() {
        return bearer(new AuthenticatedUser("EMP-009", RoleConstants.LOGISTICS, null, "Test Logistics"));
    }

    private String adminToken() {
        return bearer(new AuthenticatedUser("EMP-001", RoleConstants.GROUP_ADMIN, null, "Test Admin"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
