package com.equipcare.inventory.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.CategoryRequest;
import com.equipcare.inventory.dto.CategoryResponse;
import com.equipcare.inventory.entity.EquipmentCategory;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.RecordStatus;
import com.equipcare.inventory.mapper.CategoryMapper;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.equipcare.inventory.repository.EquipmentCategoryRepository;
import com.equipcare.inventory.repository.EquipmentModelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Equipment categories: list, create, edit (Inventory Manager).
 */
@Service
public class CategoryService {

    private final EquipmentCategoryRepository categoryRepository;
    private final EquipmentModelRepository modelRepository;
    private final EquipmentAssetRepository assetRepository;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public CategoryService(EquipmentCategoryRepository categoryRepository,
                           EquipmentModelRepository modelRepository,
                           EquipmentAssetRepository assetRepository,
                           AuditLogSender auditLogSender,
                           Clock clock) {
        this.categoryRepository = categoryRepository;
        this.modelRepository = modelRepository;
        this.assetRepository = assetRepository;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        List<CategoryResponse> categoryResponses = new ArrayList<>();
        for (EquipmentCategory category : categoryRepository.findAllByOrderByCategoryNameAsc()) {
            categoryResponses.add(toResponseWithCounts(category));
        }
        return categoryResponses;
    }

    /** Creates a category with the next CAT-xxx id. */
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String categoryName = request.getCategoryName().trim();
        String categoryCode = request.getCategoryCode().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCategoryNameIgnoreCase(categoryName)) {
            throw new BusinessException("Category name " + categoryName + " already exists");
        }
        if (categoryRepository.existsByCategoryCode(categoryCode)) {
            throw new BusinessException("Category code " + categoryCode + " already exists");
        }
        checkSplitsAndIntervals(request);

        LocalDateTime now = LocalDateTime.now(clock);
        EquipmentCategory category = new EquipmentCategory();
        category.setCategoryId(String.format(InventoryConstants.CATEGORY_ID_FORMAT,
                categoryRepository.getNextCategoryNumber()));
        category.setCreatedAt(now);
        copyRequestIntoCategory(request, categoryName, categoryCode, category);
        categoryRepository.save(category);

        auditLogSender.sendAudit(AuditAction.CATEGORY_CREATED, InventoryConstants.AUDIT_ENTITY_CATEGORY,
                category.getCategoryId(), "Created category " + categoryName + " (" + categoryCode + ")");
        return toResponseWithCounts(category);
    }

    @Transactional
    public CategoryResponse updateCategory(String categoryId, CategoryRequest request) {
        EquipmentCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", categoryId));

        String categoryName = request.getCategoryName().trim();
        String categoryCode = request.getCategoryCode().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCategoryNameIgnoreCaseAndCategoryIdNot(categoryName, categoryId)) {
            throw new BusinessException("Category name " + categoryName + " already exists");
        }
        if (categoryRepository.existsByCategoryCodeAndCategoryIdNot(categoryCode, categoryId)) {
            throw new BusinessException("Category code " + categoryCode + " already exists");
        }
        checkSplitsAndIntervals(request);

        copyRequestIntoCategory(request, categoryName, categoryCode, category);
        categoryRepository.save(category);

        auditLogSender.sendAudit(AuditAction.CATEGORY_UPDATED, InventoryConstants.AUDIT_ENTITY_CATEGORY,
                categoryId, "Updated category " + categoryName + " (" + categoryCode + ")");
        return toResponseWithCounts(category);
    }

    /** The 3 pool splits must total 100, and an interval must be at least 1 day when that check applies. */
    private void checkSplitsAndIntervals(CategoryRequest request) {
        int splitTotal = request.getPoolSplitFixedPct()
                + request.getPoolSplitSharingPct()
                + request.getPoolSplitRentalPct();
        if (splitTotal != InventoryConstants.FULL_PERCENT) {
            throw new BusinessException("Pool splits must total 100 (now " + splitTotal + ")");
        }
        if (request.getMaintenanceApplicable() && request.getDefaultMaintenanceIntervalDays() < 1) {
            throw new BusinessException("Maintenance interval must be at least 1 day");
        }
        if (request.getCalibrationApplicable() && request.getDefaultCalibrationIntervalDays() < 1) {
            throw new BusinessException("Calibration interval must be at least 1 day");
        }
    }

    private void copyRequestIntoCategory(CategoryRequest request,
                                         String categoryName,
                                         String categoryCode,
                                         EquipmentCategory category) {
        category.setCategoryName(categoryName);
        category.setCategoryCode(categoryCode);
        category.setDescription(request.getDescription());
        category.setCalibrationApplicable(request.getCalibrationApplicable());
        category.setMaintenanceApplicable(request.getMaintenanceApplicable());
        category.setDefaultMaintenanceIntervalDays(request.getDefaultMaintenanceIntervalDays());
        category.setDefaultCalibrationIntervalDays(request.getDefaultCalibrationIntervalDays());
        category.setPoolSplitFixedPct(request.getPoolSplitFixedPct());
        category.setPoolSplitSharingPct(request.getPoolSplitSharingPct());
        category.setPoolSplitRentalPct(request.getPoolSplitRentalPct());
        category.setStatus(statusOrActive(request.getStatus()));
        category.setUpdatedAt(LocalDateTime.now(clock));
    }

    private CategoryResponse toResponseWithCounts(EquipmentCategory category) {
        long modelCount = modelRepository.countByCategoryCategoryId(category.getCategoryId());
        long assetCount = assetRepository.countByModelCategoryCategoryId(category.getCategoryId());
        return CategoryMapper.toCategoryResponse(category, modelCount, assetCount);
    }

    private RecordStatus statusOrActive(RecordStatus status) {
        if (status == null) {
            return RecordStatus.ACTIVE;
        }
        return status;
    }
}
