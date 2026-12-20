package com.equipcare.logistics.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.logistics.dto.PersonnelRequest;
import com.equipcare.logistics.dto.PersonnelResponse;
import com.equipcare.logistics.service.PersonnelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Delivery drivers (logistics team and Group Admin). */
@RestController
@RequestMapping("/api/logistics/personnel")
@PreAuthorize(RoleConstants.IS_LOGISTICS_OR_GROUP_ADMIN)
public class PersonnelController {

    private final PersonnelService personnelService;

    public PersonnelController(PersonnelService personnelService) {
        this.personnelService = personnelService;
    }

    @GetMapping
    public List<PersonnelResponse> listPersonnel() {
        return personnelService.listPersonnel();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PersonnelResponse createPersonnel(@Valid @RequestBody PersonnelRequest request) {
        return personnelService.createPersonnel(request);
    }

    @PutMapping("/{personnelId}")
    public PersonnelResponse updatePersonnel(@PathVariable String personnelId,
                                             @Valid @RequestBody PersonnelRequest request) {
        return personnelService.updatePersonnel(personnelId, request);
    }
}
