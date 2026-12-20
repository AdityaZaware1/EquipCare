package com.equipcare.common.security;

import com.equipcare.common.constants.SecurityConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Creates and reads JWT login tokens (signed with HS256).
 *
 * - auth-service uses createToken(...) at login.
 * - every service uses parseToken(...) to check the token sent by React.
 *
 * The secret and the lifetime come from application.yml (see JwtProperties).
 */
public class JwtService {

    private final SecretKey signingKey;
    private final Duration tokenLifetime;

    public JwtService(String secret, long expirationMinutes) {
        // HS256 needs a key of at least 256 bits = 32 bytes. jjwt throws a clear error if it is shorter.
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.tokenLifetime = Duration.ofMinutes(expirationMinutes);
    }

    /** Builds a signed token that contains who the user is and their role. */
    public String createToken(AuthenticatedUser user) {
        return createToken(user, tokenLifetime);
    }

    /** Same as createToken(user), but with its own lifetime (the short-lived system token of the background jobs). */
    public String createToken(AuthenticatedUser user, Duration lifetime) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(lifetime);

        return Jwts.builder()
                .subject(user.getUserId())
                .claim(SecurityConstants.CLAIM_ROLE, user.getRoleId())
                .claim(SecurityConstants.CLAIM_HOSPITAL_ID, user.getHospitalId())
                .claim(SecurityConstants.CLAIM_FULL_NAME, user.getFullName())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                // Say HS256 explicitly. Otherwise jjwt picks a stronger algorithm (HS384/HS512)
                // automatically when the secret is long, and our API contract says HS256.
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Checks the signature and the expiry date, then reads the user out of the token.
     *
     * @throws JwtException if the token is fake, changed, or expired
     */
    public AuthenticatedUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String userId = claims.getSubject();
        String roleId = claims.get(SecurityConstants.CLAIM_ROLE, String.class);
        String hospitalId = claims.get(SecurityConstants.CLAIM_HOSPITAL_ID, String.class);
        String fullName = claims.get(SecurityConstants.CLAIM_FULL_NAME, String.class);

        return new AuthenticatedUser(userId, roleId, hospitalId, fullName);
    }
}
