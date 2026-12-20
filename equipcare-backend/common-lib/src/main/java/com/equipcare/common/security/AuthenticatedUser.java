package com.equipcare.common.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * The logged-in user, as read from the JWT.
 *
 * After the JwtAuthenticationFilter has checked the token, this object is stored
 * in Spring Security. Any service class can get it with:
 *
 *   AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
 */
@Getter
@AllArgsConstructor
public class AuthenticatedUser {

    /** For example "EMP-001" or "EXT-DEMO-02". */
    private final String userId;

    /** For example "ROLE-ADMIN". */
    private final String roleId;

    /** The user's hospital, for example "HOSP-001". Null = central organization. */
    private final String hospitalId;

    private final String fullName;
}
