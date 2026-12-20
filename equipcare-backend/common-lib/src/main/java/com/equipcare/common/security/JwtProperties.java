package com.equipcare.common.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT settings, read from each service's application.yml:
 *
 *   app:
 *     jwt:
 *       secret: ${JWT_SECRET:...}
 *       expiration-minutes: 480
 *
 * All services must use the SAME secret, otherwise a token made by
 * auth-service would be rejected by org-service.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** The signing key. Must be at least 32 characters long for HS256. */
    private String secret;

    /** How long a login token stays valid. */
    private long expirationMinutes;
}
