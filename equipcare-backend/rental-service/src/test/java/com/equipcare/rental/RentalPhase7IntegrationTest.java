package com.equipcare.rental;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.constants.SecurityConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.rental.client.InventoryServiceClient;
import com.equipcare.rental.client.LogisticsServiceClient;
import com.equipcare.rental.client.MaintenanceServiceClient;
import com.equipcare.rental.client.OrgServiceClient;
import com.equipcare.rental.dto.HospitalSummary;
import com.equipcare.rental.dto.LogisticsJobRequest;
import com.equipcare.rental.dto.LogisticsJobSummary;
import com.equipcare.rental.dto.NotificationRequest;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.RentalExtension;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.ExtensionStatus;
import com.equipcare.rental.enums.LogisticsJobPriority;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnType;
import com.equipcare.rental.repository.RentalExtensionRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.ReturnRequestRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.RefreshMode;
import org.junit.jupiter.api.BeforeEach;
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

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 7 tests for rental-service: the RENTAL_DUE_CHECK job with a clock the test can set, and the
 * hospital branch report numbers.
 *
 * Demo data: RNT-000101 (EXT-DEMO-01, HOSP-002) is ACTIVE from 2026-12-15 to 2026-12-24, total 18000.
 * HOSP-002 has 3 catalog items (RC-000002 and RC-000004 AVAILABLE, RC-000007 RENTED),
 * request RR-000101 APPROVED and RR-000002 REJECTED.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class RentalPhase7IntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String ACTIVE_RENTAL = "RNT-000101";
    private static final String OWNER_HOSPITAL = "HOSP-002";
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    /** A clock that the test moves to the day it needs (Clock.fixed cannot be changed). */
    static class SettableClock extends Clock {
        private Instant instant = Instant.now();

        void setDate(LocalDate date) {
            instant = date.atTime(3, 0).atZone(ZONE).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return ZONE;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @TestConfiguration
    static class SettableClockConfig {
        @Bean
        @Primary
        SettableClock settableClock() {
            return new SettableClock();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SettableClock clock;

    @Autowired
    private RentalRepository rentalRepository;

    @Autowired
    private ReturnRequestRepository returnRepository;

    @Autowired
    private RentalExtensionRepository extensionRepository;

    @MockitoBean
    private InventoryServiceClient inventoryServiceClient;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private LogisticsServiceClient logisticsServiceClient;

    @MockitoBean
    private MaintenanceServiceClient maintenanceServiceClient;

    @BeforeEach
    void setUp() {
        when(logisticsServiceClient.createJob(any())).thenReturn(new LogisticsJobSummary("LJ-TEST", "PENDING"));
        HospitalSummary hospital = new HospitalSummary();
        hospital.setHospitalId(OWNER_HOSPITAL);
        hospital.setHospitalName("St. Jude Surgical & Trauma Center");
        when(orgServiceClient.listHospitals()).thenReturn(List.of(hospital));
    }

    @Test
    void dueReminderIsSentOnlyOnce() throws Exception {
        clock.setDate(LocalDate.of(2026, 12, 23));
        runJob().andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.itemsChanged").value(1));
        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getDueReminderSentAt()).isNotNull();
        assertThat(capturedNotifications()).anyMatch(notification -> "EXT-DEMO-01".equals(notification.getTargetUserId())
                && "/renter/rentals".equals(notification.getLinkPath()));

        runJob().andExpect(status().isOk()).andExpect(jsonPath("$.itemsChanged").value(0));
        assertThat(returnRepository.count()).isZero();
    }

    @Test
    void overdueRentalIsReturnedAutomaticallyOnlyOnce() throws Exception {
        clock.setDate(LocalDate.of(2026, 12, 26));
        runJob().andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.summary").value("0 reminders sent, 1 automatic returns started, 0 extension alerts sent"));

        List<ReturnRequest> returns = returnRepository.findAll();
        assertThat(returns).hasSize(1);
        ReturnRequest autoReturn = returns.get(0);
        assertThat(autoReturn.getReturnType()).isEqualTo(ReturnType.AUTO_DUE_DATE);
        assertThat(autoReturn.getCreatedBy()).isEqualTo(SecurityConstants.SYSTEM_USER_ID);
        assertThat(autoReturn.getReason()).isEqualTo("Rental period ended on 2026-12-24");
        assertThat(autoReturn.getPreferredDate()).isEqualTo(LocalDate.of(2026, 12, 26));
        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getStatus())
                .isEqualTo(RentalStatus.RETURN_REQUESTED);

        ArgumentCaptor<LogisticsJobRequest> jobCaptor = ArgumentCaptor.forClass(LogisticsJobRequest.class);
        verify(logisticsServiceClient).createJob(jobCaptor.capture());
        assertThat(jobCaptor.getValue().getPriority()).isEqualTo(LogisticsJobPriority.HIGH);
        assertThat(jobCaptor.getValue().getPickupAddress()).isEqualTo("Flat 301, Green Heights, Pune, Maharashtra - 411014");

        runJob().andExpect(status().isOk()).andExpect(jsonPath("$.itemsChanged").value(0));
        assertThat(returnRepository.count()).isEqualTo(1);
        verify(logisticsServiceClient, times(1)).createJob(any());
    }

    @Test
    void pendingExtensionStopsTheAutoReturnAndAlertsTheHospitalOnce() throws Exception {
        savePendingExtension();
        clock.setDate(LocalDate.of(2026, 12, 26));

        runJob().andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("0 reminders sent, 0 automatic returns started, 1 extension alerts sent"));
        runJob().andExpect(status().isOk()).andExpect(jsonPath("$.itemsChanged").value(0));

        assertThat(returnRepository.count()).isZero();
        long hospitalAlerts = capturedNotifications().stream()
                .filter(notification -> OWNER_HOSPITAL.equals(notification.getTargetHospitalId())
                        && "/hospital/rental-history".equals(notification.getLinkPath()))
                .count();
        assertThat(hospitalAlerts).isEqualTo(1);
    }

    @Test
    void failedLogisticsCallMakesTheRunFailedAndChangesNothing() throws Exception {
        when(logisticsServiceClient.createJob(any())).thenThrow(new RuntimeException("Connection refused"));
        clock.setDate(LocalDate.of(2026, 12, 26));

        runJob().andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));
        assertThat(returnRepository.count()).isZero();
        assertThat(rentalRepository.findById(ACTIVE_RENTAL).orElseThrow().getStatus()).isEqualTo(RentalStatus.ACTIVE);
    }

    @Test
    void hospitalReportNumbersComeFromTheDatabase() throws Exception {
        clock.setDate(LocalDate.of(2026, 12, 20));
        mockMvc.perform(get("/api/rental/reports/hospital").header(AUTHORIZATION, hospitalManagerToken(OWNER_HOSPITAL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hospitalId").value(OWNER_HOSPITAL))
                .andExpect(jsonPath("$.hospitalName").value("St. Jude Surgical & Trauma Center"))
                .andExpect(jsonPath("$.rentalRevenue").value(18000))
                .andExpect(jsonPath("$.earnedRevenue").value(0))
                .andExpect(jsonPath("$.openRevenue").value(18000))
                .andExpect(jsonPath("$.utilizationRate").value(33))
                .andExpect(jsonPath("$.catalogAssets").value(3))
                .andExpect(jsonPath("$.activeRentals").value(1))
                .andExpect(jsonPath("$.completedRentals").value(0))
                .andExpect(jsonPath("$.approvedRequests").value(1))
                .andExpect(jsonPath("$.rejectedRequests").value(1))
                .andExpect(jsonPath("$.pendingRequests").value(0))
                .andExpect(jsonPath("$.averageRentalDays").value(10.0))
                .andExpect(jsonPath("$.monthlyRevenue.length()").value(6))
                .andExpect(jsonPath("$.monthlyRevenue[0].month").value("2026-07"))
                .andExpect(jsonPath("$.monthlyRevenue[0].revenue").value(0))
                .andExpect(jsonPath("$.monthlyRevenue[5].label").value("Dec"))
                .andExpect(jsonPath("$.monthlyRevenue[5].revenue").value(18000))
                .andExpect(jsonPath("$.topEquipment[0].catalogItemId").value("RC-000007"))
                .andExpect(jsonPath("$.topEquipment[0].rentals").value(1))
                .andExpect(jsonPath("$.categoryDistribution.length()").value(3));

        // Inventory Manager must name the hospital; the renter may not read the report at all.
        mockMvc.perform(get("/api/rental/reports/hospital").header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/rental/reports/hospital/catalog-rows?hospitalId=" + OWNER_HOSPITAL)
                        .header(AUTHORIZATION, inventoryManagerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].statusLabel").value("Rented"))
                .andExpect(jsonPath("$[2].location").value("St. Jude Surgical & Trauma Center"));
        mockMvc.perform(get("/api/rental/reports/hospital").header(AUTHORIZATION, renterToken()))
                .andExpect(status().isForbidden());
    }

    private void savePendingExtension() {
        Rental rental = rentalRepository.findById(ACTIVE_RENTAL).orElseThrow();
        RentalExtension extension = new RentalExtension();
        extension.setExtensionId("EXT-000901");
        extension.setRentalId(ACTIVE_RENTAL);
        extension.setRenterId(rental.getRenterId());
        extension.setHospitalId(rental.getHospitalId());
        extension.setPreviousEndDate(rental.getEndDate());
        extension.setRequestedEndDate(rental.getEndDate().plusDays(5));
        extension.setAddedDays(5);
        extension.setAddedCost(new BigDecimal("9000"));
        extension.setStatus(ExtensionStatus.PENDING);
        extension.setRequestedBy(rental.getRenterId());
        extension.setCreatedAt(LocalDateTime.of(2026, 12, 23, 10, 0));
        extensionRepository.save(extension);
    }

    private ResultActions runJob() throws Exception {
        return mockMvc.perform(post("/api/rental/scheduler/run")
                .header(AUTHORIZATION, adminToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("jobName", "RENTAL_DUE_CHECK"))));
    }

    private List<NotificationRequest> capturedNotifications() {
        ArgumentCaptor<NotificationRequest> captor = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(orgServiceClient, atLeastOnce()).createNotification(captor.capture());
        return captor.getAllValues();
    }

    private String hospitalManagerToken(String hospitalId) {
        return bearer(new AuthenticatedUser("EMP-005", RoleConstants.HOSPITAL_MANAGER, hospitalId, "Test Manager"));
    }

    private String inventoryManagerToken() {
        return bearer(new AuthenticatedUser("EMP-002", RoleConstants.INVENTORY_MANAGER, null, "Test Inventory"));
    }

    private String renterToken() {
        return bearer(new AuthenticatedUser("EXT-DEMO-01", RoleConstants.EXTERNAL_RENTER, null, "Test Renter"));
    }

    private String adminToken() {
        return bearer(new AuthenticatedUser("EMP-001", RoleConstants.GROUP_ADMIN, null, "Test Admin"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
