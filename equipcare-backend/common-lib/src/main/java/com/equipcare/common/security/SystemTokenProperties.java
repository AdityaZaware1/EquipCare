package com.equipcare.common.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Phase 7: settings of the short-lived system token used by background jobs, read from application.yml:
 *
 *   app:
 *     system-token:
 *       expiration-minutes: 5
 *
 * A service that has no background jobs never uses the token, so it does not need the setting:
 * the value then stays at DEFAULT_EXPIRATION_MINUTES.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.system-token")
public class SystemTokenProperties {

    /** Used only when application.yml has no app.system-token.expiration-minutes. */
    public static final long DEFAULT_EXPIRATION_MINUTES = 5;

    /** How long one system token stays valid. Short, because a new one is made for every call. */
    private long expirationMinutes = DEFAULT_EXPIRATION_MINUTES;
}
