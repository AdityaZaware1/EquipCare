package com.equipcare.org;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.constants.ValidationConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
import com.equipcare.org.dto.HospitalRequest;
import com.equipcare.org.dto.RoleRequest;
import com.equipcare.org.enums.ActiveStatus;
import com.equipcare.org.repository.HospitalRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for org-service, against a REAL temporary PostgreSQL 16 (zonky embedded database).
 * Login tokens are made directly with the shared JwtService (auth-service is not needed).
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY)
class OrgServiceIntegrationTest {

    private static final String AUTHORIZATION = "Authorization";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private HospitalRepository hospitalRepository;

    @Test
    void adminCreatesHospitalWithNextIdAndAuditLog() throws Exception {
        HospitalRequest request = HospitalRequest.builder()
                .hospitalName("Green Valley Hospital")
                .hospitalCode("gvh")
                .address("1 Lake Road")
                .city("Hyderabad")
                .state("Telangana")
                .contactPhone("9848050505")
                .email("ops.gvh@equipcare.org")
                .build();

        // 4 hospitals are seeded, so the database sequence gives HOSP-005.
        // The code is saved in uppercase, and the default distance comes from application.yml.
        mockMvc.perform(post("/api/org/hospitals")
                        .header(AUTHORIZATION, adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hospitalId").value("HOSP-005"))
                .andExpect(jsonPath("$.hospitalCode").value("GVH"))
                .andExpect(jsonPath("$.distanceFromCentralKm").value(20))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(get("/api/org/audit-logs").param("action", "HOSPITAL_CREATED")
                        .header(AUTHORIZATION, adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entityId").value("HOSP-005"))
                .andExpect(jsonPath("$[0].actorId").value("EMP-001"))
                .andExpect(jsonPath("$[0].sourceService").value("org-service"));
    }

    @Test
    void nonAdminCannotCreateHospitalButCanListThem() throws Exception {
        String managerToken = bearerToken("EMP-004", RoleConstants.HOSPITAL_MANAGER, "HOSP-001");
        HospitalRequest request = HospitalRequest.builder()
                .hospitalName("Not Allowed Hospital")
                .hospitalCode("NAH")
                .address("2 Side Street")
                .city("Hyderabad")
                .state("Telangana")
                .build();

        mockMvc.perform(post("/api/org/hospitals")
                        .header(AUTHORIZATION, managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You do not have permission to do this"));

        mockMvc.perform(get("/api/org/hospitals").header(AUTHORIZATION, managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].hospitalId").value("HOSP-001"));
    }

    @Test
    void builtInRoleCannotBeDeactivated() throws Exception {
        RoleRequest request = RoleRequest.builder()
                .roleName("Logistics Team")
                .description("Transport team")
                .status(ActiveStatus.INACTIVE)
                .permissions(List.of("VIEW_TRANSFERS"))
                .build();

        mockMvc.perform(put("/api/org/roles/" + RoleConstants.LOGISTICS)
                        .header(AUTHORIZATION, adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Built-in roles cannot be deactivated"));
    }

    @Test
    void notificationReadStateIsPerUser() throws Exception {
        String inventoryToken = bearerToken("EMP-002", RoleConstants.INVENTORY_MANAGER, null);
        String logisticsToken = bearerToken("EMP-009", RoleConstants.LOGISTICS, null);

        // NOTIF-000001 is a welcome message for everyone. EMP-002 marks it as read ...
        mockMvc.perform(patch("/api/org/notifications/NOTIF-000001/read").header(AUTHORIZATION, inventoryToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/org/notifications/me").header(AUTHORIZATION, inventoryToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].notificationId").value("NOTIF-000001"))
                .andExpect(jsonPath("$[0].read").value(true));

        // ... but for EMP-009 it is still unread. Admin-only notifications are not visible to EMP-009.
        mockMvc.perform(get("/api/org/notifications/me").header(AUTHORIZATION, logisticsToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].notificationId").value("NOTIF-000001"))
                .andExpect(jsonPath("$[0].read").value(false));
    }

    // ---------------- Phase 8: phone and email rules ----------------

    @ParameterizedTest
    @ValueSource(strings = {"5123456789", "98480", "+91-98480-10002"})
    void hospitalWithInvalidPhoneReturns400WithFieldError(String badPhone) throws Exception {
        HospitalRequest request = hospitalBody("9848050444", "ops.cpnw@equipcare.org");
        request.setContactPhone(badPhone);

        mockMvc.perform(put("/api/org/hospitals/HOSP-004")
                        .header(AUTHORIZATION, adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.contactPhone").value(ValidationConstants.PHONE_MESSAGE));
    }

    @Test
    void hospitalWithInvalidEmailReturns400WithFieldError() throws Exception {
        HospitalRequest request = hospitalBody("9848050444", "a@b");

        mockMvc.perform(put("/api/org/hospitals/HOSP-004")
                        .header(AUTHORIZATION, adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value(ValidationConstants.EMAIL_MESSAGE));
    }

    /** A valid phone (with spaces around it) and a mixed-case email: saved trimmed and in lower case. */
    @Test
    void hospitalWithValidPhoneAndEmailIsSavedNormalized() throws Exception {
        HospitalRequest request = hospitalBody(" 9848050444 ", "OPS.CPNW@EquipCare.org");

        mockMvc.perform(put("/api/org/hospitals/HOSP-004")
                        .header(AUTHORIZATION, adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contactPhone").value("9848050444"))
                .andExpect(jsonPath("$.email").value("ops.cpnw@equipcare.org"));
    }

    /** Flyway V2 replaced the seeded landline numbers with demo mobile numbers. */
    @Test
    void seededLandlinesWereReplacedByMobileNumbers() {
        assertThat(hospitalRepository.findById("HOSP-001").orElseThrow().getContactPhone()).isEqualTo("9848050101");
        assertThat(hospitalRepository.findById("HOSP-002").orElseThrow().getContactPhone()).isEqualTo("9848050202");
    }

    private HospitalRequest hospitalBody(String contactPhone, String email) {
        return HospitalRequest.builder()
                .hospitalName("CarePlus North Wing (Standby)")
                .hospitalCode("CPNW")
                .address("910 Outer Ring Parkway")
                .city("Medchal")
                .state("Telangana")
                .contactPhone(contactPhone)
                .email(email)
                .distanceFromCentralKm(36)
                .build();
    }

    private String adminToken() {
        return bearerToken("EMP-001", RoleConstants.GROUP_ADMIN, null);
    }

    private String bearerToken(String userId, String roleId, String hospitalId) {
        AuthenticatedUser user = new AuthenticatedUser(userId, roleId, hospitalId, "Test User");
        return "Bearer " + jwtService.createToken(user);
    }
}
