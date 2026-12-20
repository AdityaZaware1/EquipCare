package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.CategoryRequest;
import com.equipcare.inventory.dto.CategoryResponse;
import com.equipcare.inventory.service.CategoryService;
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

/**
 * Equipment categories. Every staff member can read; only the Inventory Manager can change.
 */
@RestController
@RequestMapping("/api/inventory/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_STAFF)
    public List<CategoryResponse> listCategories() {
        return categoryService.listCategories();
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        return categoryService.createCategory(request);
    }

    @PutMapping("/{categoryId}")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public CategoryResponse updateCategory(@PathVariable String categoryId,
                                           @Valid @RequestBody CategoryRequest request) {
        return categoryService.updateCategory(categoryId, request);
    }
}
