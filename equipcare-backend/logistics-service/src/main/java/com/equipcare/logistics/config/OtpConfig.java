package com.equipcare.logistics.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;

/**
 * Tools for the handover OTP.
 *   - SecureRandom: an unpredictable random number generator (java.util.Random is guessable).
 *   - BCrypt: we store only a hash of the OTP, the same way passwords are stored, so nobody who reads
 *     the database (or a logistics user) can see the OTP.
 */
@Configuration
public class OtpConfig {

    @Bean
    public SecureRandom otpRandom() {
        return new SecureRandom();
    }

    @Bean
    public PasswordEncoder otpHashEncoder() {
        return new BCryptPasswordEncoder();
    }
}
