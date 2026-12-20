package com.equipcare.auth.controller;

import com.equipcare.auth.dto.LoginRequest;
import com.equipcare.auth.dto.LoginResponse;
import com.equipcare.auth.dto.RegisterRequest;
import com.equipcare.auth.dto.UserResponse;
import com.equipcare.auth.service.AuthService;
import com.equipcare.common.constants.RoleConstants;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login, sign up and "who am I". No business logic here: it only calls AuthService.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Public. Returns a JWT token plus the user. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest loginRequest) {
        return authService.login(loginRequest);
    }

    /** Public. An external renter creates an account. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest registerRequest) {
        return authService.register(registerRequest);
    }

    /** Any logged-in user: returns their own details. */
    @GetMapping("/me")
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public UserResponse getMyProfile() {
        return authService.getCurrentUserProfile();
    }
}
