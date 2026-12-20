package com.equipcare.logistics;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.constants.ValidationConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.logistics.client.OrgServiceClient;
import com.equipcare.logistics.client.RentalServiceClient;
import com.equipcare.logistics.dto.AssignJobRequest;
import com.equipcare.logistics.dto.CreateJobRequest;
import com.equipcare.logistics.dto.NotificationRequest;
import com.equipcare.logistics.dto.PersonnelRequest;
import com.equipcare.logistics.dto.StageChangeRequest;
import com.equipcare.logistics.dto.VerifyOtpRequest;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.DeliveryPersonnel;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.enums.JobPriority;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
import com.equipcare.logistics.enums.PersonnelStatus;
import com.equipcare.logistics.repository.DeliveryPersonnelRepository;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.RefreshMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for logistics-service: real temporary PostgreSQL (Flyway tables + demo data),
 * org-service and rental-service replaced by Mockito mocks. The database is reset before every test.
 *
 * Demo data: drivers DP-001 ... DP-004 (all AVAILABLE), the completed job LJ-000001 / DLV-000001,
 * so a new job is LJ-000002 and its delivery DLV-000002.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class LogisticsServiceIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String DEMO_RENTER = "EXT-DEMO-01";
    private static final String RENTAL_ID = "RNT-TEST";
    private static final String NEW_JOB = "LJ-000002";
    private static final String NEW_DELIVERY = "DLV-000002";
    private static final Pattern OTP_IN_MESSAGE = Pattern.compile("Handover OTP: (\\d{6})");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Autowired
    private DeliveryPersonnelRepository personnelRepository;

    @Autowired
    private LogisticsJobRepository jobRepository;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @MockitoBean
    private RentalServiceClient rentalServiceClient;

    @Test
    void otpIsHashedNeverReturnedAndSentOnlyToTheRenter() throws Exception {
        createDeliveryJob();
        // The new job is announced to the central Logistics team: role only, no hospital.
        List<NotificationRequest> afterCreate = capturedNotifications();
        assertThat(afterCreate).anyMatch(notification -> notification.getTargetRoles().contains(RoleConstants.LOGISTICS)
                && notification.getTargetHospitalId() == null);

        String assignBody = assignDriver("DP-001").andExpect(status().isOk())
                .andExpect(jsonPath("$.jobStatus").value("ASSIGNED"))
                .andExpect(jsonPath("$.stage").value("PACKED"))
                .andExpect(jsonPath("$.otpHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String otp = latestOtp();

        assertThat(assignBody).doesNotContain(otp);
        Delivery delivery = deliveryRepository.findById(NEW_DELIVERY).orElseThrow();
        assertThat(delivery.getOtpHash()).isNotEqualTo(otp).startsWith("$2");
        String deliveryBody = mockMvc.perform(get("/api/logistics/deliveries/" + NEW_DELIVERY)
                        .header(AUTHORIZATION, renterToken(DEMO_RENTER)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(deliveryBody).doesNotContain(otp).doesNotContain("otpHash");

        NotificationRequest otpNotification = capturedNotifications().stream()
                .filter(notification -> notification.getMessage().contains(otp)).findFirst().orElseThrow();
        assertThat(otpNotification.getTargetUserId()).isEqualTo(DEMO_RENTER);
        assertThat(otpNotification.getTargetHospitalId()).isNull();
        verify(rentalServiceClient).rentalDispatched(eq(RENTAL_ID), any());
    }

    @Test
    void stagesCannotBeSkippedAndOtpNeedsReachedDestination() throws Exception {
        createDeliveryJob();
        assignDriver("DP-001").andExpect(status().isOk());

        changeStage(DeliveryStage.IN_TRANSIT)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The next stage of delivery DLV-000002 is Shipped"));
        changeStage(DeliveryStage.DELIVERED).andExpect(status().isBadRequest());
        verifyOtp("123456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Mark the delivery as Reached Destination first"));

        changeStage(DeliveryStage.SHIPPED).andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("SHIPPED"));
    }

    @Test
    void wrongOtpCountsAttemptsAndLocksUntilANewOtpIsSent() throws Exception {
        createDeliveryJob();
        assignDriver("DP-001").andExpect(status().isOk());
        String firstOtp = latestOtp();
        driveToDestination();
        String wrongOtp = firstOtp.equals("000000") ? "111111" : "000000";

        verifyOtp(wrongOtp)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Incorrect OTP (4 attempts left)"));
        for (int attempt = 2; attempt <= 5; attempt++) {
            verifyOtp(wrongOtp).andExpect(status().isBadRequest());
        }
        assertThat(deliveryRepository.findById(NEW_DELIVERY).orElseThrow().getOtpFailedAttempts()).isEqualTo(5);
        verifyOtp(firstOtp)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Too many wrong OTP attempts. Ask the receiver to send a new OTP."));

        perform(post("/api/logistics/deliveries/" + NEW_DELIVERY + "/resend-otp"), renterToken("EXT-DEMO-02"), null)
                .andExpect(status().isForbidden());
        perform(post("/api/logistics/deliveries/" + NEW_DELIVERY + "/resend-otp"), renterToken(DEMO_RENTER), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sentAt").exists());
        String newOtp = latestOtp();

        verifyOtp(newOtp)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("DELIVERED"));
        assertThat(jobRepository.findById(NEW_JOB).orElseThrow().getStatus()).isEqualTo(JobStatus.COMPLETED);
        assertThat(personnelRepository.findById("DP-001").orElseThrow().getStatus()).isEqualTo(PersonnelStatus.AVAILABLE);
        assertThat(deliveryRepository.findById(NEW_DELIVERY).orElseThrow().getOtpHash()).isNull();
        verify(rentalServiceClient).rentalDelivered(eq(RENTAL_ID), any());
    }

    @Test
    void assignNeedsAnAvailableDriverAndAPendingJob() throws Exception {
        createDeliveryJob();
        DeliveryPersonnel driver = personnelRepository.findById("DP-002").orElseThrow();
        driver.setStatus(PersonnelStatus.OFF_DUTY);
        personnelRepository.save(driver);

        assignDriver("DP-002")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Driver Priya Singh is not available (OFF_DUTY)"));
        assignDriver("DP-001").andExpect(status().isOk());
        assertThat(personnelRepository.findById("DP-001").orElseThrow().getStatus()).isEqualTo(PersonnelStatus.BUSY);
        assignDriver("DP-003")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Job LJ-000002 is already ASSIGNED"));
    }

    @Test
    void assignIsRolledBackWhenRentalServiceIsDown() throws Exception {
        createDeliveryJob();
        doThrow(new RuntimeException("Connection refused")).when(rentalServiceClient).rentalDispatched(anyString(), any());

        assignDriver("DP-001").andExpect(status().isServiceUnavailable());
        assertThat(jobRepository.findById(NEW_JOB).orElseThrow().getStatus()).isEqualTo(JobStatus.PENDING_ASSIGNMENT);
        assertThat(personnelRepository.findById("DP-001").orElseThrow().getStatus()).isEqualTo(PersonnelStatus.AVAILABLE);
        assertThat(deliveryRepository.findById(NEW_DELIVERY)).isEmpty();
    }

    @Test
    void creatingTheSameJobTwiceReturnsTheExistingJob() throws Exception {
        createDeliveryJob();
        perform(post("/api/logistics/jobs"), hospitalManagerToken(), deliveryJobBody())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobId").value(NEW_JOB));
        perform(post("/api/logistics/jobs"), logisticsToken(), deliveryJobBody())
                .andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    private void createDeliveryJob() throws Exception {
        perform(post("/api/logistics/jobs"), hospitalManagerToken(), deliveryJobBody())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobId").value(NEW_JOB))
                .andExpect(jsonPath("$.status").value("PENDING_ASSIGNMENT"));
    }

    // ---------------- Phase 8: phone rule for drivers ----------------

    @ParameterizedTest
    @ValueSource(strings = {"5123456789", "98480", "+91-98480-10002"})
    void driverWithInvalidPhoneReturns400WithFieldError(String badPhone) throws Exception {
        perform(post("/api/logistics/personnel"), logisticsToken(), driverBody(badPhone))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.phone").value(ValidationConstants.PHONE_MESSAGE));
    }

    @Test
    void driverWithValidPhoneIsSavedAsTenDigits() throws Exception {
        perform(post("/api/logistics/personnel"), logisticsToken(), driverBody(" 7012345678 "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").value("7012345678"));
    }

    /** Flyway V3 turned the seeded "+91 9822011001" into 10 digits. */
    @Test
    void seededDriverPhonesWereConvertedToTenDigits() {
        assertThat(personnelRepository.findById("DP-001").orElseThrow().getPhone()).isEqualTo("9822011001");
    }

    private PersonnelRequest driverBody(String phone) {
        return PersonnelRequest.builder().fullName("Test Driver").phone(phone)
                .vehicleNumber("TS09AB0001").vehicleType("Light Cargo Van").build();
    }

    private CreateJobRequest deliveryJobBody() {
        return CreateJobRequest.builder()
                .jobType(JobType.RENTAL_DELIVERY).priority(JobPriority.HIGH)
                .rentalId(RENTAL_ID).rentalRequestId("RR-TEST").catalogItemId("RC-TEST").assetId("EQ-TEST")
                .equipmentName("Test Monitor").hospitalId("HOSP-001").renterId(DEMO_RENTER).receiverUserId(DEMO_RENTER)
                .pickupAddress("Metro Care General Hospital").dropAddress("Flat 301, Green Heights, Pune")
                .expectedDate(LocalDate.of(2026, 12, 21)).build();
    }

    private ResultActions assignDriver(String personnelId) throws Exception {
        AssignJobRequest body = new AssignJobRequest(personnelId, "MH12AB1234",
                LocalDateTime.of(2026, 12, 21, 10, 30), "Handle with care");
        return perform(post("/api/logistics/jobs/" + NEW_JOB + "/assign"), logisticsToken(), body);
    }

    private void driveToDestination() throws Exception {
        changeStage(DeliveryStage.SHIPPED).andExpect(status().isOk());
        changeStage(DeliveryStage.IN_TRANSIT).andExpect(status().isOk());
        changeStage(DeliveryStage.REACHED_DESTINATION).andExpect(status().isOk());
    }

    private ResultActions changeStage(DeliveryStage stage) throws Exception {
        return perform(post("/api/logistics/deliveries/" + NEW_DELIVERY + "/stage"), logisticsToken(),
                new StageChangeRequest(stage));
    }

    private ResultActions verifyOtp(String otp) throws Exception {
        return perform(post("/api/logistics/deliveries/" + NEW_DELIVERY + "/verify-otp"), logisticsToken(),
                new VerifyOtpRequest(otp));
    }

    private List<NotificationRequest> capturedNotifications() {
        ArgumentCaptor<NotificationRequest> captor = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(orgServiceClient, atLeastOnce()).createNotification(captor.capture());
        return captor.getAllValues();
    }

    /** The receiver reads the OTP in their notification; the test reads it from the last OTP notification. */
    private String latestOtp() {
        String otp = null;
        for (NotificationRequest notification : capturedNotifications()) {
            Matcher matcher = OTP_IN_MESSAGE.matcher(notification.getMessage());
            if (matcher.find()) {
                otp = matcher.group(1);
            }
        }
        assertThat(otp).as("an OTP notification was sent").isNotNull();
        return otp;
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

    private String hospitalManagerToken() {
        return bearer(new AuthenticatedUser("EMP-004", RoleConstants.HOSPITAL_MANAGER, "HOSP-001", "Test Manager"));
    }

    private String logisticsToken() {
        return bearer(new AuthenticatedUser("EMP-009", RoleConstants.LOGISTICS, null, "Test Logistics"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
