package com.equipcare.maintenance.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.maintenance.dto.PostReturnRequest;
import com.equipcare.maintenance.dto.PostReturnResponse;
import com.equipcare.maintenance.service.PostReturnService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Phase 6 internal endpoint, called by rental-service with the Hospital Manager's token. */
@RestController
@RequestMapping("/api/maintenance/internal")
public class PostReturnController {

    private final PostReturnService postReturnService;

    public PostReturnController(PostReturnService postReturnService) {
        this.postReturnService = postReturnService;
    }

    @PostMapping("/post-return")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public PostReturnResponse createPostReturnChecks(@Valid @RequestBody PostReturnRequest request) {
        return postReturnService.createPostReturnChecks(request);
    }
}
