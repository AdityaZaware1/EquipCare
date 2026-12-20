package com.equipcare.rental.config;

import com.equipcare.common.feign.AuthHeaderForwardingInterceptor;
import com.equipcare.common.security.SystemTokenProvider;
import org.springframework.context.annotation.Bean;

/**
 * Settings for our Feign clients.
 * It adds the interceptor that copies the user's "Authorization" header onto calls to inventory-service, org-service,
 * logistics-service and maintenance-service.
 *
 * Not annotated with @Configuration on purpose: it is only used by the clients that name it
 * in @FeignClient(configuration = FeignConfig.class).
 */
public class FeignConfig {

    @Bean
    public AuthHeaderForwardingInterceptor authHeaderForwardingInterceptor(SystemTokenProvider systemTokenProvider) {
        // Phase 7: without an incoming request (a background job) the interceptor uses the system token.
        return new AuthHeaderForwardingInterceptor(systemTokenProvider);
    }
}
