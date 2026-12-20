package com.equipcare.maintenance;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.constants.ValidationConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.maintenance.client.InventoryServiceClient;
import com.equipcare.maintenance.client.OrgServiceClient;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.CalibrationRecordRequest;
import com.equipcare.maintenance.dto.CertifyTicketRequest;
import com.equipcare.maintenance.dto.CreateSanitizationRequestRequest;
import com.equipcare.maintenance.dto.CreateTicketRequest;
import com.equipcare.maintenance.dto.InspectionRecordRequest;
import com.equipcare.maintenance.dto.MaintenanceRecordRequest;
import com.equipcare.maintenance.dto.SanitizeAssetRequest;
import com.equipcare.maintenance.entity.SanitizationRequest;
import com.equipcare.maintenance.enums.CalibrationResult;
import com.equipcare.maintenance.enums.CertifiedCondition;
import com.equipcare.maintenance.enums.EquipmentCondition;
import com.equipcare.maintenance.enums.InspectionResult;
import com.equipcare.maintenance.enums.MaintenanceOutcome;
import com.equipcare.maintenance.enums.MaintenanceType;
import com.equipcare.maintenance.enums.ReadinessCheckType;
import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import com.equipcare.maintenance.enums.TicketStatus;
import com.equipcare.maintenance.repository.MaintenanceRecordRepository;
import com.equipcare.maintenance.repository.MaintenanceTicketRepository;
import com.equipcare.maintenance.repository.SanitizationRequestRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.RefreshMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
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
 * Integration tests for maintenance-service: real temporary PostgreSQL (Flyway tables + demo data),
 * inventory-service and org-service replaced by Mockito mocks. The database is reset before every test.
 *
 * Demo data: MNT-000001..3, CAL-000001..3, INSP-000001..2, SAN-000001..2 exist, so new ids continue from there.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY, refresh = RefreshMode.BEFORE_EACH_TEST_METHOD)
class MaintenanceServiceIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String ASSET_AT_HOSP_001 = "EQ-VNT-000003";
    private static final String ASSET_AT_HOSP_002 = "EQ-VNT-000006";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MaintenanceRecordRepository maintenanceRecordRepository;

    @Autowired
    private MaintenanceTicketRepository ticketRepository;

    @Autowired
    private SanitizationRequestRepository sanitizationRequestRepository;

    @MockitoBean
    private InventoryServiceClient inventoryServiceClient;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    /** Two assets exist in "inventory"; every readiness update answers "now AVAILABLE". */
    @BeforeEach
    void mockInventory() {
        when(inventoryServiceClient.getAsset(ASSET_AT_HOSP_001)).thenReturn(asset(ASSET_AT_HOSP_001, "HOSP-001"));
        when(inventoryServiceClient.getAsset(ASSET_AT_HOSP_002)).thenReturn(asset(ASSET_AT_HOSP_002, "HOSP-002"));
        when(inventoryServiceClient.updateReadiness(anyString(), any()))
                .thenReturn(new AssetSummary(ASSET_AT_HOSP_001, "ICU Mechanical Ventilator", "SN-1", "HOSP-001",
                        "AVAILABLE", "GOOD", LocalDate.of(2027, 6, 1)));
    }

    @Test
    void calibrationValidWithoutCertificateReturns400() throws Exception {
        CalibrationRecordRequest body = CalibrationRecordRequest.builder()
                .resultStatus(CalibrationResult.VALID).build();

        perform(post("/api/maintenance/assets/" + ASSET_AT_HOSP_001 + "/calibration"), maintenanceToken(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Certificate number is required for a VALID or DUE_SOON calibration"));
        verify(inventoryServiceClient, never()).updateReadiness(anyString(), any());
    }

    @Test
    void calibrationValidStoresNextDueDateFromInventory() throws Exception {
        CalibrationRecordRequest body = CalibrationRecordRequest.builder()
                .resultStatus(CalibrationResult.VALID).certificateNo("CERT-TEST-1").build();

        perform(post("/api/maintenance/assets/" + ASSET_AT_HOSP_001 + "/calibration"), maintenanceToken(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calibrationId").value("CAL-000004"))
                .andExpect(jsonPath("$.nextDueDate").value("2027-06-01"))
                .andExpect(jsonPath("$.equipmentName").value("ICU Mechanical Ventilator"));
        verify(inventoryServiceClient).updateReadiness(eq(ASSET_AT_HOSP_001), argThat(request ->
                request.getCheckType() == ReadinessCheckType.CALIBRATION
                        && "VALID".equals(request.getCalibrationStatus())
                        && "CAL-000004".equals(request.getReferenceId())));
    }

    @Test
    void inspectionFailedIsSentToInventory() throws Exception {
        InspectionRecordRequest body = InspectionRecordRequest.builder()
                .result(InspectionResult.FAILED).checklistScore(40).notes("Alarm does not sound").build();

        perform(post("/api/maintenance/assets/" + ASSET_AT_HOSP_001 + "/inspection"), maintenanceToken(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inspectionId").value("INSP-000003"))
                .andExpect(jsonPath("$.result").value("FAILED"));
        verify(inventoryServiceClient).updateReadiness(eq(ASSET_AT_HOSP_001), argThat(request ->
                request.getCheckType() == ReadinessCheckType.INSPECTION
                        && "FAILED".equals(request.getInspectionStatus())));
        verify(orgServiceClient).createNotification(argThat(notification ->
                notification.getTargetHospitalId() == null
                        && notification.getTargetRoles().contains(RoleConstants.INVENTORY_MANAGER)));
    }

    @Test
    void maintenanceClearedWithCostRecordsExpense() throws Exception {
        MaintenanceRecordRequest body = MaintenanceRecordRequest.builder()
                .maintenanceType(MaintenanceType.CORRECTIVE).outcomeStatus(MaintenanceOutcome.CLEARED)
                .cost(new BigDecimal("1800.50")).notes("Replaced valve").build();

        perform(post("/api/maintenance/assets/" + ASSET_AT_HOSP_001 + "/maintenance"), maintenanceToken(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maintenanceId").value("MNT-000004"))
                .andExpect(jsonPath("$.outcomeStatus").value("CLEARED"))
                .andExpect(jsonPath("$.hospitalId").value("HOSP-001"));

        verify(inventoryServiceClient).updateReadiness(eq(ASSET_AT_HOSP_001), argThat(request ->
                request.getCheckType() == ReadinessCheckType.MAINTENANCE
                        && "CLEARED".equals(request.getMaintenanceStatus())));
        verify(inventoryServiceClient).recordExpense(argThat(expense ->
                "MAINTENANCE".equals(expense.getExpenseType())
                        && "CENTRAL_BIOMED".equals(expense.getCostCenter())
                        && new BigDecimal("1800.50").compareTo(expense.getAmount()) == 0
                        && "MNT-000004".equals(expense.getReferenceId())));
    }

    @Test
    void inventoryFailureReturns503AndSavesNothing() throws Exception {
        when(inventoryServiceClient.updateReadiness(anyString(), any()))
                .thenThrow(new RuntimeException("Connection refused"));
        long recordsBefore = maintenanceRecordRepository.count();
        MaintenanceRecordRequest body = MaintenanceRecordRequest.builder()
                .maintenanceType(MaintenanceType.PREVENTIVE).outcomeStatus(MaintenanceOutcome.CLEARED).build();

        perform(post("/api/maintenance/assets/" + ASSET_AT_HOSP_001 + "/maintenance"), maintenanceToken(), body)
                .andExpect(status().isServiceUnavailable());

        assertThat(maintenanceRecordRepository.count()).isEqualTo(recordsBefore);
    }

    @Test
    void hospitalManagerCannotRaiseTicketForOtherHospitalAsset() throws Exception {
        perform(post("/api/maintenance/tickets"), hospitalManagerToken("HOSP-001"), ticketBody(ASSET_AT_HOSP_002))
                .andExpect(status().isForbidden());
        assertThat(ticketRepository.count()).isZero();
    }

    @Test
    void certifyTicketIssuesCertificateAndCompletesTicket() throws Exception {
        String ticketId = raiseTicket();
        verify(inventoryServiceClient).updateReadiness(eq(ASSET_AT_HOSP_001), argThat(request ->
                "REQUIRED".equals(request.getMaintenanceStatus())));

        perform(post("/api/maintenance/tickets/" + ticketId + "/assign"), maintenanceToken(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignedTechnicianId").value("EMP-007"));

        CertifyTicketRequest certify = new CertifyTicketRequest(CertifiedCondition.GOOD, "Valve replaced");
        perform(post("/api/maintenance/tickets/" + ticketId + "/certify"), maintenanceToken(), certify)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.certificateNo").value("MCERT-000001"))
                .andExpect(jsonPath("$.certifiedCondition").value("GOOD"));

        assertThat(ticketRepository.findById(ticketId).orElseThrow().getStatus()).isEqualTo(TicketStatus.COMPLETED);
        assertThat(maintenanceRecordRepository.findByAssetIdOrderByPerformedAtDescMaintenanceIdDesc(ASSET_AT_HOSP_001))
                .anyMatch(record -> ticketId.equals(record.getTicketId())
                        && record.getMaintenanceType() == MaintenanceType.CORRECTIVE
                        && record.getOutcomeStatus() == MaintenanceOutcome.CLEARED);
        verify(inventoryServiceClient).updateReadiness(eq(ASSET_AT_HOSP_001), argThat(request ->
                "CLEARED".equals(request.getMaintenanceStatus()) && "GOOD".equals(request.getCondition())));
        // The Hospital Manager of HOSP-001 is told (hospital-targeted notification).
        verify(orgServiceClient).createNotification(argThat(notification ->
                "HOSP-001".equals(notification.getTargetHospitalId())));
    }

    @Test
    void certifyAsNeedsRepairReturns400() throws Exception {
        String ticketId = raiseTicket();
        CertifyTicketRequest certify = new CertifyTicketRequest(CertifiedCondition.NEEDS_REPAIR, null);
        perform(post("/api/maintenance/tickets/" + ticketId + "/certify"), maintenanceToken(), certify)
                .andExpect(status().isBadRequest());
    }

    @Test
    void sanitizeAssetIssuesCertificateAndCompletesRequest() throws Exception {
        CreateSanitizationRequestRequest requestBody = CreateSanitizationRequestRequest.builder()
                .assetId(ASSET_AT_HOSP_001).reason("Visible soiling after transfer").build();
        String requestId = readString(perform(post("/api/maintenance/sanitization/requests"),
                hospitalManagerToken("HOSP-001"), requestBody).andExpect(status().isCreated()), "$.requestId");

        SanitizeAssetRequest sanitize = SanitizeAssetRequest.builder().condition(EquipmentCondition.GOOD).build();
        perform(post("/api/maintenance/sanitization/assets/" + ASSET_AT_HOSP_001), sanitizationToken(), sanitize)
                .andExpect(status().isOk())
                // The seed has SAN-000001 and SAN-000002, so the sequence gives SAN-000003.
                .andExpect(jsonPath("$.certificateNo").value("SAN-000003"))
                .andExpect(jsonPath("$.requestId").value(requestId))
                .andExpect(jsonPath("$.protocol").value("UV-C + Medical Grade Bio-Disinfection (NABH SOP)"));

        SanitizationRequest completed = sanitizationRequestRepository.findById(requestId).orElseThrow();
        assertThat(completed.getStatus()).isEqualTo(SanitizationRequestStatus.COMPLETED);
        assertThat(completed.getCertificateNo()).isEqualTo("SAN-000003");
        verify(inventoryServiceClient).updateReadiness(eq(ASSET_AT_HOSP_001), argThat(request ->
                request.getCheckType() == ReadinessCheckType.SANITIZATION && "GOOD".equals(request.getCondition())));

        mockMvc.perform(get("/api/maintenance/sanitization/certificates?assetId=" + ASSET_AT_HOSP_001)
                        .header(AUTHORIZATION, hospitalManagerToken("HOSP-001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].certificateNo").value("SAN-000003"));
    }

    @Test
    void hospitalManagerSeesOnlyOwnHospitalRecords() throws Exception {
        // Demo data: CAL-000003 belongs to HOSP-003, CAL-000002 to the central warehouse.
        mockMvc.perform(get("/api/maintenance/records/calibration").header(AUTHORIZATION, hospitalManagerToken("HOSP-001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].calibrationId").value("CAL-000001"));
    }

    // ---------------- Phase 8: optional contact phone + date checks ----------------

    @ParameterizedTest
    @ValueSource(strings = {"5123456789", "98480", "+91-98480-10002"})
    void ticketWithInvalidContactPhoneReturns400WithFieldError(String badPhone) throws Exception {
        CreateTicketRequest body = ticketBody(ASSET_AT_HOSP_001);
        body.setContactPhone(badPhone);

        perform(post("/api/maintenance/tickets"), hospitalManagerToken("HOSP-001"), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.contactPhone").value(ValidationConstants.PHONE_MESSAGE));
    }

    /** The contact phone is optional: an empty value is not checked and is saved as "no phone". */
    @Test
    void ticketWithEmptyContactPhoneIsAccepted() throws Exception {
        CreateTicketRequest body = ticketBody(ASSET_AT_HOSP_001);
        body.setContactPhone("   ");

        perform(post("/api/maintenance/tickets"), hospitalManagerToken("HOSP-001"), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contactPhone").value(nullValue()));
    }

    @Test
    void ticketWithExpectedDateInThePastReturns400() throws Exception {
        CreateTicketRequest body = ticketBody(ASSET_AT_HOSP_001);
        body.setExpectedDate(LocalDate.now().minusDays(2));

        perform(post("/api/maintenance/tickets"), hospitalManagerToken("HOSP-001"), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MaintenanceConstants.EXPECTED_DATE_IN_PAST_MESSAGE));
    }

    private String raiseTicket() throws Exception {
        return readString(perform(post("/api/maintenance/tickets"), hospitalManagerToken("HOSP-001"),
                ticketBody(ASSET_AT_HOSP_001))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.source").value("HOSPITAL_MANAGER")), "$.ticketId");
    }

    private CreateTicketRequest ticketBody(String assetId) {
        return CreateTicketRequest.builder().assetId(assetId).issue("Pressure alarm keeps sounding")
                .contactPhone("9000000002").build();
    }

    private AssetSummary asset(String assetId, String hospitalId) {
        return new AssetSummary(assetId, "ICU Mechanical Ventilator", "SN-" + assetId, hospitalId,
                "AVAILABLE", "EXCELLENT", LocalDate.of(2027, 3, 19));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        request.header(AUTHORIZATION, token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        }
        return mockMvc.perform(request);
    }

    private String readString(ResultActions result, String jsonPath) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), jsonPath);
    }

    private String maintenanceToken() {
        return bearer(new AuthenticatedUser("EMP-007", RoleConstants.MAINTENANCE, null, "Test Maintenance"));
    }

    private String sanitizationToken() {
        return bearer(new AuthenticatedUser("EMP-013", RoleConstants.SANITIZATION, null, "Test Sanitization"));
    }

    private String hospitalManagerToken(String hospitalId) {
        return bearer(new AuthenticatedUser("EMP-004", RoleConstants.HOSPITAL_MANAGER, hospitalId, "Test Manager"));
    }

    private String bearer(AuthenticatedUser user) {
        return "Bearer " + jwtService.createToken(user);
    }
}
