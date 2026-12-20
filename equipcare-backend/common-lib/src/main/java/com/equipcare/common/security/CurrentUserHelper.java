package com.equipcare.common.security;

import com.equipcare.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Small helper to get the logged-in user anywhere in the service layer.
 *
 * Example:
 *   AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
 *   String userId = currentUser.getUserId();
 *
 * Never trust a userId or hospitalId sent by React in the request body;
 * always use the one from the token (this helper).
 */
public final class CurrentUserHelper {

    private CurrentUserHelper() {
    }

    /** Returns the logged-in user, or throws 401 if nobody is logged in. */
    public static AuthenticatedUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser)) {
            throw new UnauthorizedException("You are not logged in");
        }
        return (AuthenticatedUser) authentication.getPrincipal();
    }
}
