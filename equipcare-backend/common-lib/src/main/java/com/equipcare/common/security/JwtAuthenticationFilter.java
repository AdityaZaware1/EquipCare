package com.equipcare.common.security;

import com.equipcare.common.constants.SecurityConstants;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Runs once for EVERY request, before the controller.
 *
 * 1. Reads the header  "Authorization: Bearer <token>".
 * 2. If the token is valid, tells Spring Security who the user is
 *    (principal = AuthenticatedUser, authority = the role id, e.g. "ROLE-ADMIN").
 * 3. If there is no token, or it is invalid/expired, it does nothing.
 *    Spring Security will then answer 401 for any protected URL.
 *
 * It is NOT a Spring bean on purpose: each service's SecurityConfig creates it
 * with "new", so it is added only to the security chain (and not twice).
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = readBearerToken(request);

        if (token != null) {
            authenticateWithToken(token);
        }

        // Always continue to the next filter / controller.
        filterChain.doFilter(request, response);
    }

    /** Returns the token text, or null if the header is missing or not a Bearer token. */
    private String readBearerToken(HttpServletRequest request) {
        String header = request.getHeader(SecurityConstants.AUTHORIZATION_HEADER);
        if (header == null || !header.startsWith(SecurityConstants.BEARER_PREFIX)) {
            return null;
        }
        return header.substring(SecurityConstants.BEARER_PREFIX.length());
    }

    /** Checks the token and, if it is valid, stores the user in Spring Security. */
    private void authenticateWithToken(String token) {
        try {
            AuthenticatedUser user = jwtService.parseToken(token);
            SimpleGrantedAuthority roleAuthority = new SimpleGrantedAuthority(user.getRoleId());

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(user, null, List.of(roleAuthority));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException exception) {
            // Bad or expired token: we do not log the user in. Spring will return 401.
            LOGGER.debug("Rejected JWT: {}", exception.getMessage());
            SecurityContextHolder.clearContext();
        }
    }
}
