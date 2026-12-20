package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.CatalogFilter;
import com.equipcare.rental.dto.CatalogItemResponse;
import com.equipcare.rental.dto.CreateCatalogItemRequest;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.UpdateCatalogItemRequest;
import com.equipcare.rental.service.CatalogQueryService;
import com.equipcare.rental.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The rental catalog: browse (renters and staff) and manage (Hospital Manager, own hospital). */
@RestController
@RequestMapping("/api/rental/catalog")
public class CatalogController {

    private final CatalogQueryService catalogQueryService;
    private final CatalogService catalogService;

    public CatalogController(CatalogQueryService catalogQueryService, CatalogService catalogService) {
        this.catalogQueryService = catalogQueryService;
        this.catalogService = catalogService;
    }

    /** All filters are optional: ?category=IMAGING&hospitalId=HOSP-001&bookableOnly=true&search=mri */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_CATALOG_VIEWER)
    public List<CatalogItemResponse> listCatalog(@ModelAttribute CatalogFilter filter) {
        return catalogQueryService.listCatalog(filter);
    }

    /** RENTAL_POOL assets of the Hospital Manager's hospital that are not listed yet. */
    @GetMapping("/publishable-assets")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public List<RentalAssetView> listPublishableAssets() {
        return catalogService.listPublishableAssets();
    }

    @GetMapping("/{catalogItemId}")
    @PreAuthorize(RoleConstants.IS_CATALOG_VIEWER)
    public CatalogItemResponse getCatalogItem(@PathVariable String catalogItemId) {
        return catalogQueryService.getCatalogItem(catalogItemId);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogItemResponse createCatalogItem(@Valid @RequestBody CreateCatalogItemRequest request) {
        return catalogService.createCatalogItem(request);
    }

    @PutMapping("/{catalogItemId}")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public CatalogItemResponse updateCatalogItem(@PathVariable String catalogItemId,
                                                 @Valid @RequestBody UpdateCatalogItemRequest request) {
        return catalogService.updateCatalogItem(catalogItemId, request);
    }

    @PostMapping("/{catalogItemId}/publish")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public CatalogItemResponse publish(@PathVariable String catalogItemId) {
        return catalogService.publish(catalogItemId);
    }

    @PostMapping("/{catalogItemId}/unpublish")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public CatalogItemResponse unpublish(@PathVariable String catalogItemId) {
        return catalogService.unpublish(catalogItemId);
    }
}
