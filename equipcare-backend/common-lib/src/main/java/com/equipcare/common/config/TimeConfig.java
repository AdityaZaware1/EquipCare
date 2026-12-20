package com.equipcare.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * One shared Clock in the application's time zone (app.time-zone in application.yml,
 * for example "Asia/Kolkata").
 *
 * Services write  LocalDateTime.now(clock)  instead of  LocalDateTime.now(),
 * so every date is in the same, configured time zone (and tests can use a fixed clock).
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock appClock(@Value("${app.time-zone}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }
}
