package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.ModelRequest;
import com.equipcare.inventory.dto.ModelResponse;
import com.equipcare.inventory.service.ModelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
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
 * Equipment models. Every staff member can read; only the Inventory Manager can change.
 */
@RestController
@RequestMapping("/api/inventory/models")
public class ModelController {

    private final ModelService modelService;

    public ModelController(ModelService modelService) {
        this.modelService = modelService;
    }

    /** Add ?categoryId=CAT-CRIT to get only the models of one category. */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_STAFF)
    public List<ModelResponse> listModels(@RequestParam(required = false) String categoryId) {
        return modelService.listModels(categoryId);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    @ResponseStatus(HttpStatus.CREATED)
    public ModelResponse createModel(@Valid @RequestBody ModelRequest request) {
        return modelService.createModel(request);
    }

    @PutMapping("/{modelId}")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public ModelResponse updateModel(@PathVariable String modelId, @Valid @RequestBody ModelRequest request) {
        return modelService.updateModel(modelId, request);
    }
}
