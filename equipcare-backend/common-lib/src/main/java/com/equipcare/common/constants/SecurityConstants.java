package com.equipcare.common.constants;

/**
 * Security-related text values shared by every service.
 */
public final class SecurityConstants {

    /** The HTTP header that carries the login token. */
    public static final String AUTHORIZATION_HEADER = "Authorization";

    /** The token in the header looks like: "Bearer eyJhbGciOi..." */
    public static final String BEARER_PREFIX = "Bearer ";

    /** Names of the extra values (claims) we store inside the JWT. */
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_HOSPITAL_ID = "hospitalId";
    public static final String CLAIM_FULL_NAME = "fullName";

    /** Phase 7: the fixed user of the background jobs (see SystemTokenProvider). It has no hospital. */
    public static final String SYSTEM_USER_ID = "SYSTEM-SCHEDULER";
    public static final String SYSTEM_USER_FULL_NAME = "EquipCare Scheduler";

    /**
     * URLs that every service leaves open (no token needed):
     * Swagger UI (API documentation), the health check and Spring's error page.
     */
    public static final String[] PUBLIC_PATHS = {
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/actuator/health",
            "/error"
    };

    /** Private constructor: nobody should create an object of this class. */
    private SecurityConstants() {
    }
}
