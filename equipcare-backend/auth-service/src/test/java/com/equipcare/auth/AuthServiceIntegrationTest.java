package com.equipcare.auth;

import com.equipcare.auth.client.OrgServiceClient;
import com.equipcare.auth.dto.CreateUserRequest;
import com.equipcare.auth.dto.LoginRequest;
import com.equipcare.auth.dto.RegisterRequest;
import com.equipcare.auth.dto.RoleSummary;
import com.equipcare.auth.dto.UpdateRenterProfileRequest;
import com.equipcare.auth.entity.AppUser;
import com.equipcare.auth.entity.RenterProfile;
import com.equipcare.auth.repository.AppUserRepository;
import com.equipcare.auth.repository.RenterProfileRepository;
import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.constants.ValidationConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.JwtService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for auth-service.
 *
 * They start the whole Spring Boot app against a REAL, temporary PostgreSQL 16
 * (zonky embedded database), so Flyway, JPA and security are all tested together.
 * org-service is NOT running, so its Feign client is replaced by a Mockito mock.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = DatabaseProvider.ZONKY)
class AuthServiceIntegrationTest {

    /** A password used only inside these tests (not a demo password). */
    private static final String TEST_PASSWORD = "test-pass-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrgServiceClient orgServiceClient;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private RenterProfileRepository renterProfileRepository;

    @Test
    void registeredRenterCanLogInAndReadOwnProfile() throws Exception {
        RegisterRequest registerRequest = buildRegisterRequest("new.renter@citycare.org");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(startsWith("EXT-")))
                .andExpect(jsonPath("$.roleId").value(RoleConstants.EXTERNAL_RENTER))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Email is case-insensitive at login.
        LoginRequest loginRequest = new LoginRequest("NEW.RENTER@citycare.org", TEST_PASSWORD);
        String loginJson = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(notNullValue()))
                .andExpect(jsonPath("$.user.email").value("new.renter@citycare.org"))
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(loginJson).get("token").asText();
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Dr. Riya Sharma"));
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        LoginRequest loginRequest = new LoginRequest("admin@equipcare.org", "definitely-wrong");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email/user ID or password"));
    }

    @Test
    void registerWithExistingEmailReturns400() throws Exception {
        // partner@external-demo.org is one of the seeded demo renters.
        RegisterRequest registerRequest = buildRegisterRequest("partner@external-demo.org");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Email is already registered"));
    }

    @Test
    void requestWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void nonAdminCannotListEmployees() throws Exception {
        String inventoryManagerToken = createToken("EMP-002", RoleConstants.INVENTORY_MANAGER);

        mockMvc.perform(get("/api/auth/users").header("Authorization", "Bearer " + inventoryManagerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void adminCreatesEmployeeWithNextIdAndAuditLog() throws Exception {
        when(orgServiceClient.getRole(RoleConstants.LOGISTICS))
                .thenReturn(new RoleSummary(RoleConstants.LOGISTICS, "Logistics Team", "ACTIVE"));
        String adminToken = createToken("EMP-001", RoleConstants.GROUP_ADMIN);

        CreateUserRequest request = CreateUserRequest.builder()
                .fullName("Test Driver")
                .email("test.driver@equipcare.org")
                .phoneNumber("9000000001")
                .roleId(RoleConstants.LOGISTICS)
                .password(TEST_PASSWORD)
                .build();

        // The seed data ends at EMP-013, so the database sequence gives EMP-014.
        mockMvc.perform(post("/api/auth/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value("EMP-014"))
                .andExpect(jsonPath("$.hospitalId").value(nullValue()));

        verify(orgServiceClient).createAuditLog(any());
    }

    /** Phase 5: a renter edits their own profile; the other demo renters' rows stay unchanged (bug #11). */
    @Test
    void renterProfileUpdateOnlyTouchesOwnRow() throws Exception {
        RenterProfile otherProfileBefore = renterProfileRepository.findById("EXT-DEMO-03").orElseThrow();
        String otherAddressBefore = otherProfileBefore.getAddress();
        UpdateRenterProfileRequest request = UpdateRenterProfileRequest.builder()
                .fullName("Dr. Neha K.").phone("9000011111").organizationName("LifeCare Nursing Home Pvt")
                .organizationType("Nursing Home").address("Plot 15, Baner Road, Pune - 411045").city("Pune").build();

        mockMvc.perform(put("/api/auth/me/profile")
                        .header("Authorization", "Bearer " + createToken("EXT-DEMO-02", RoleConstants.EXTERNAL_RENTER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("EXT-DEMO-02"))
                .andExpect(jsonPath("$.email").value("renter2@lifecare.in"))
                .andExpect(jsonPath("$.organizationName").value("LifeCare Nursing Home Pvt"))
                .andExpect(jsonPath("$.city").value("Pune"));

        AppUser updatedUser = appUserRepository.findById("EXT-DEMO-02").orElseThrow();
        assertThat(updatedUser.getFullName()).isEqualTo("Dr. Neha K.");
        assertThat(updatedUser.getPhoneNumber()).isEqualTo("9000011111");
        assertThat(renterProfileRepository.findById("EXT-DEMO-03").orElseThrow().getAddress())
                .isEqualTo(otherAddressBefore);
        assertThat(appUserRepository.findById("EXT-DEMO-03").orElseThrow().getFullName()).isEqualTo("Rohan Deshpande");

        mockMvc.perform(get("/api/auth/me/profile")
                        .header("Authorization", "Bearer " + createToken("EXT-DEMO-03", RoleConstants.EXTERNAL_RENTER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizationName").value("Apollo Home Care Services"))
                .andExpect(jsonPath("$.organizationType").value("Home Care"));
    }

    @Test
    void staffCannotOpenRenterProfile() throws Exception {
        mockMvc.perform(get("/api/auth/me/profile")
                        .header("Authorization", "Bearer " + createToken("EMP-001", RoleConstants.GROUP_ADMIN)))
                .andExpect(status().isForbidden());
    }

    // ---------------- Phase 8: phone and email rules ----------------

    /** Too short, wrong first digit, or with +91 and dashes: all rejected with the phone message. */
    @ParameterizedTest
    @ValueSource(strings = {"5123456789", "98480", "+91-98480-10002"})
    void registerWithInvalidPhoneReturns400WithFieldError(String badPhone) throws Exception {
        RegisterRequest registerRequest = buildRegisterRequest("phone.check@citycare.org");
        registerRequest.setPhoneNumber(badPhone);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.phoneNumber").value(ValidationConstants.PHONE_MESSAGE));
    }

    /** "a@b" passes the old @Email check, but not the new rule (the domain needs a dot). */
    @Test
    void registerWithInvalidEmailReturns400WithFieldError() throws Exception {
        RegisterRequest registerRequest = buildRegisterRequest("a@b");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value(ValidationConstants.EMAIL_MESSAGE));
    }

    /** Spaces around the values are removed before the check; the email is saved in lower case. */
    @Test
    void registerTrimsPhoneAndSavesEmailInLowerCase() throws Exception {
        RegisterRequest registerRequest = buildRegisterRequest("  Mixed.Case@CityCare.ORG ");
        registerRequest.setPhoneNumber(" 9848012345 ");

        String responseJson = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String newUserId = objectMapper.readTree(responseJson).get("userId").asText();
        AppUser savedUser = appUserRepository.findById(newUserId).orElseThrow();
        assertThat(savedUser.getEmail()).isEqualTo("mixed.case@citycare.org");
        assertThat(savedUser.getPhoneNumber()).isEqualTo("9848012345");
    }

    @Test
    void renterProfileWithInvalidPhoneReturns400() throws Exception {
        UpdateRenterProfileRequest request = UpdateRenterProfileRequest.builder()
                .fullName("Dr. Neha K.").phone("5123456789").organizationName("LifeCare Nursing Home")
                .address("Plot 14, Baner Road, Pune - 411045").build();

        mockMvc.perform(put("/api/auth/me/profile")
                        .header("Authorization", "Bearer " + createToken("EXT-DEMO-02", RoleConstants.EXTERNAL_RENTER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.phone").value(ValidationConstants.PHONE_MESSAGE));
    }

    /** Flyway V3 turned the seeded "+91-98480-10002" style numbers into 10 digits. */
    @Test
    void seededPhonesWereConvertedToTenDigits() {
        assertThat(appUserRepository.findById("EMP-002").orElseThrow().getPhoneNumber()).isEqualTo("9848010002");
        assertThat(renterProfileRepository.findById("EXT-DEMO-01").orElseThrow().getAlternatePhone())
                .isEqualTo("9876543211");
    }

    private RegisterRequest buildRegisterRequest(String email) {
        return RegisterRequest.builder()
                .fullName("Dr. Riya Sharma")
                .organizationName("City Care Clinic")
                .email(email)
                .phoneNumber("9876543210")
                .address("Street 1, Pune, Maharashtra - 411001")
                .password(TEST_PASSWORD)
                .build();
    }

    private String createToken(String userId, String roleId) {
        return jwtService.createToken(new AuthenticatedUser(userId, roleId, null, "Test User"));
    }
}
