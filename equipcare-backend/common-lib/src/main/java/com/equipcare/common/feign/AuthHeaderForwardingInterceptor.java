package com.equipcare.common.feign;

import com.equipcare.common.constants.SecurityConstants;
import com.equipcare.common.security.SystemTokenProvider;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * When service A calls service B with OpenFeign, service B also wants a login token.
 * This interceptor copies the "Authorization" header of the request that A received
 * (from React) onto the Feign call to B. So B sees the same logged-in user.
 *
 * Phase 7: when there is NO incoming HTTP request (a background job), there is nothing to copy.
 * Then the interceptor sends a short-lived token of the system user instead (see SystemTokenProvider).
 *
 * It is NOT a Spring bean here, because not every service uses Feign.
 * A service that uses Feign registers it in its own FeignConfig:
 *
 *   @Bean
 *   public AuthHeaderForwardingInterceptor authHeaderForwardingInterceptor(SystemTokenProvider systemTokenProvider) {
 *       return new AuthHeaderForwardingInterceptor(systemTokenProvider);
 *   }
 */
public class AuthHeaderForwardingInterceptor implements RequestInterceptor {

    private final SystemTokenProvider systemTokenProvider;

    public AuthHeaderForwardingInterceptor(SystemTokenProvider systemTokenProvider) {
        this.systemTokenProvider = systemTokenProvider;
    }

    @Override
    public void apply(RequestTemplate template) {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        // No incoming HTTP request (a scheduled job): call the other service as the system user.
        if (attributes == null) {
            String systemToken = systemTokenProvider.createSystemToken();
            template.header(SecurityConstants.AUTHORIZATION_HEADER, SecurityConstants.BEARER_PREFIX + systemToken);
            return;
        }

        HttpServletRequest incomingRequest = attributes.getRequest();
        String authorizationHeader = incomingRequest.getHeader(SecurityConstants.AUTHORIZATION_HEADER);
        if (authorizationHeader != null) {
            template.header(SecurityConstants.AUTHORIZATION_HEADER, authorizationHeader);
        }
    }
}
