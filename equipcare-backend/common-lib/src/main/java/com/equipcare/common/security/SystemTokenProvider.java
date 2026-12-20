package com.equipcare.common.security;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.constants.SecurityConstants;

import java.time.Duration;

/**
 * Phase 7: a background job (for example the nightly due-date check) has no logged-in user, so there is
 * no JWT to forward when it calls another service. This class creates a short-lived JWT for the fixed
 * system user "SYSTEM-SCHEDULER" with role ROLE-SYSTEM and no hospital.
 *
 * Nobody can log in as this user: there is no user row and no role row for it. Only a service that holds
 * the JWT secret can create the token. Other services accept it only on the endpoints that allow
 * RoleConstants.SYSTEM.
 *
 * Created once in JwtConfig.
 */
public class SystemTokenProvider {

    private final JwtService jwtService;
    private final Duration tokenLifetime;

    public SystemTokenProvider(JwtService jwtService, long expirationMinutes) {
        this.jwtService = jwtService;
        this.tokenLifetime = Duration.ofMinutes(expirationMinutes);
    }

    /** The system user, as it appears in the token and in "who did it" columns. */
    public AuthenticatedUser getSystemUser() {
        return new AuthenticatedUser(SecurityConstants.SYSTEM_USER_ID, RoleConstants.SYSTEM, null,
                SecurityConstants.SYSTEM_USER_FULL_NAME);
    }

    /** A fresh signed token for the system user (a new one for every call, so it never runs out mid-job). */
    public String createSystemToken() {
        return jwtService.createToken(getSystemUser(), tokenLifetime);
    }
}
