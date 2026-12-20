package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.scheduler.RunJobRequest;
import com.equipcare.common.scheduler.SchedulerJobResponse;
import com.equipcare.common.scheduler.SchedulerRunResponse;
import com.equipcare.inventory.service.SchedulerRunService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Phase 7: the background jobs of this service, for the Group Admin (list, last runs, "Run now"). */
@RestController
@RequestMapping("/api/inventory/scheduler")
@PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
public class SchedulerController {

    private final SchedulerRunService schedulerRunService;

    public SchedulerController(SchedulerRunService schedulerRunService) {
        this.schedulerRunService = schedulerRunService;
    }

    @GetMapping("/runs")
    public List<SchedulerRunResponse> listRuns(
            @RequestParam(defaultValue = "${app.scheduler.default-run-limit}") int limit) {
        return schedulerRunService.listRuns(limit);
    }

    @PostMapping("/run")
    public SchedulerRunResponse runJob(@Valid @RequestBody RunJobRequest request) {
        return schedulerRunService.runManually(request.getJobName().trim());
    }

    @GetMapping("/jobs")
    public List<SchedulerJobResponse> listJobs() {
        return schedulerRunService.listJobs();
    }
}
