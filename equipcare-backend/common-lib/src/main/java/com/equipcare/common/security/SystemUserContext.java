package com.equipcare.common.security;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.List;
import java.util.function.Supplier;

/**
 * Phase 7: runs a piece of work AS THE SYSTEM USER, for the background jobs.
 *
 * Why is this needed?
 *   1. The reused business logic reads "who is doing this" with CurrentUserHelper (for example the
 *      "created by" of a return). During the job that must be SYSTEM-SCHEDULER, not nobody.
 *   2. When the Group Admin presses "Run now", the job runs inside the admin's HTTP request. We hide that
 *      request for the duration of the job, so AuthHeaderForwardingInterceptor sends the SYSTEM token to
 *      other services (not the admin's token). That way a job behaves the same whether it is started
 *      by the clock or by hand.
 *
 * Everything is put back exactly as it was afterwards, even when the work throws an exception.
 */
public final class SystemUserContext {

    private SystemUserContext() {
    }

    public static <T> T runAsSystemUser(AuthenticatedUser systemUser, Supplier<T> work) {
        RequestAttributes savedRequest = RequestContextHolder.getRequestAttributes();
        SecurityContext savedSecurityContext = SecurityContextHolder.getContext();

        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.setContext(createSystemSecurityContext(systemUser));
        try {
            return work.get();
        } finally {
            SecurityContextHolder.setContext(savedSecurityContext);
            RequestContextHolder.setRequestAttributes(savedRequest);
        }
    }

    private static SecurityContext createSystemSecurityContext(AuthenticatedUser systemUser) {
        SimpleGrantedAuthority roleAuthority = new SimpleGrantedAuthority(systemUser.getRoleId());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(systemUser, null, List.of(roleAuthority));
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(authentication);
        return securityContext;
    }
}
