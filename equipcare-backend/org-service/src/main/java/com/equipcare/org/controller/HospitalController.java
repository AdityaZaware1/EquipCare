package com.equipcare.org.controller;

import com.equipcare.org.dto.HospitalRequest;
import com.equipcare.org.dto.HospitalResponse;
import com.equipcare.org.dto.StatusUpdateRequest;
import com.equipcare.org.service.HospitalService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Hospital branches. Everyone logged in can read; only the Group Admin can change.
 */
@RestController
@RequestMapping("/api/org/hospitals")
public class HospitalController {

    private final HospitalService hospitalService;

    public HospitalController(HospitalService hospitalService) {
        this.hospitalService = hospitalService;
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public List<HospitalResponse> listHospitals() {
        return hospitalService.listHospitals();
    }

    @GetMapping("/{hospitalId}")
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public HospitalResponse getHospital(@PathVariable String hospitalId) {
        return hospitalService.getHospital(hospitalId);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public HospitalResponse createHospital(@Valid @RequestBody HospitalRequest request) {
        return hospitalService.createHospital(request);
    }

    @PutMapping("/{hospitalId}")
    @PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
    public HospitalResponse updateHospital(@PathVariable String hospitalId,
                                           @Valid @RequestBody HospitalRequest request) {
        return hospitalService.updateHospital(hospitalId, request);
    }

    @PatchMapping("/{hospitalId}/status")
    @PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
    public HospitalResponse updateHospitalStatus(@PathVariable String hospitalId,
                                                 @Valid @RequestBody StatusUpdateRequest request) {
        return hospitalService.updateHospitalStatus(hospitalId, request.getStatus());
    }
}
