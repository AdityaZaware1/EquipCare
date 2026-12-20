package com.equipcare.logistics.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.logistics.dto.AssignJobRequest;
import com.equipcare.logistics.dto.CreateJobRequest;
import com.equipcare.logistics.dto.DeliveryResponse;
import com.equipcare.logistics.dto.JobResponse;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
import com.equipcare.logistics.service.AssignmentService;
import com.equipcare.logistics.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Logistics jobs: created by rental-service, listed and assigned by the logistics team. */
@RestController
@RequestMapping("/api/logistics/jobs")
public class JobController {

    private final JobService jobService;
    private final AssignmentService assignmentService;

    public JobController(JobService jobService, AssignmentService assignmentService) {
        this.jobService = jobService;
        this.assignmentService = assignmentService;
    }

    /** Called by rental-service with the token of the user who approved / returned / recalled. */
    @PostMapping
    @PreAuthorize(RoleConstants.IS_LOGISTICS_JOB_CREATOR)
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse createJob(@Valid @RequestBody CreateJobRequest request) {
        return jobService.createJob(request);
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_LOGISTICS_OR_GROUP_ADMIN)
    public List<JobResponse> listJobs(@RequestParam(required = false) JobStatus status,
                                      @RequestParam(required = false) JobType type) {
        return jobService.listJobs(status, type);
    }

    @GetMapping("/{jobId}")
    @PreAuthorize(RoleConstants.IS_LOGISTICS_OR_GROUP_ADMIN)
    public JobResponse getJob(@PathVariable String jobId) {
        return jobService.getJob(jobId);
    }

    @PostMapping("/{jobId}/assign")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public DeliveryResponse assignJob(@PathVariable String jobId, @Valid @RequestBody AssignJobRequest request) {
        return assignmentService.assign(jobId, request);
    }
}
