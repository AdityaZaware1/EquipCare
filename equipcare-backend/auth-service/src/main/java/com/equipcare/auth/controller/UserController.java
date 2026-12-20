package com.equipcare.auth.controller;

import com.equipcare.auth.dto.CreateUserRequest;
import com.equipcare.auth.dto.UpdateUserRequest;
import com.equipcare.auth.dto.UpdateUserStatusRequest;
import com.equipcare.auth.dto.UserResponse;
import com.equipcare.auth.service.UserService;
import com.equipcare.common.constants.RoleConstants;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Employee management. Every method is for the Group Admin only.
 */
@RestController
@RequestMapping("/api/auth/users")
@PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** Staff list. Add ?includeRenters=true to also get the external renters. */
    @GetMapping
    public List<UserResponse> listUsers(@RequestParam(defaultValue = "false") boolean includeRenters) {
        return userService.listUsers(includeRenters);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    @PutMapping("/{userId}")
    public UserResponse updateUser(@PathVariable String userId, @Valid @RequestBody UpdateUserRequest request) {
        return userService.updateUser(userId, request);
    }

    @PatchMapping("/{userId}/status")
    public UserResponse updateUserStatus(@PathVariable String userId,
                                         @Valid @RequestBody UpdateUserStatusRequest request) {
        return userService.updateUserStatus(userId, request.getStatus());
    }
}
