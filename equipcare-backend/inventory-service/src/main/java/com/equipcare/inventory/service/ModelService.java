package com.equipcare.inventory.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.ModelRequest;
import com.equipcare.inventory.dto.ModelResponse;
import com.equipcare.inventory.entity.EquipmentCategory;
import com.equipcare.inventory.entity.EquipmentModel;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.RecordStatus;
import com.equipcare.inventory.mapper.ModelMapper;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.equipcare.inventory.repository.EquipmentCategoryRepository;
import com.equipcare.inventory.repository.EquipmentModelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Equipment models: list (optionally of one category), create, edit (Inventory Manager).
 */
@Service
public class ModelService {

    private final EquipmentModelRepository modelRepository;
    private final EquipmentCategoryRepository categoryRepository;
    private final EquipmentAssetRepository assetRepository;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public ModelService(EquipmentModelRepository modelRepository,
                        EquipmentCategoryRepository categoryRepository,
                        EquipmentAssetRepository assetRepository,
                        AuditLogSender auditLogSender,
                        Clock clock) {
        this.modelRepository = modelRepository;
        this.categoryRepository = categoryRepository;
        this.assetRepository = assetRepository;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    /** categoryId null or empty = all models. */
    @Transactional(readOnly = true)
    public List<ModelResponse> listModels(String categoryId) {
        List<EquipmentModel> models;
        if (categoryId == null || categoryId.isBlank()) {
            models = modelRepository.findAllByOrderByModelIdAsc();
        } else {
            models = modelRepository.findByCategoryCategoryIdOrderByModelIdAsc(categoryId);
        }

        List<ModelResponse> modelResponses = new ArrayList<>();
        for (EquipmentModel model : models) {
            modelResponses.add(toResponseWithCount(model));
        }
        return modelResponses;
    }

    /** Creates a model with the next MOD-xxx id. */
    @Transactional
    public ModelResponse createModel(ModelRequest request) {
        EquipmentCategory category = findActiveCategory(request.getCategoryId());
        String manufacturer = request.getManufacturer().trim();
        String modelNumber = request.getModelNumber().trim();
        if (modelRepository.existsByManufacturerIgnoreCaseAndModelNumberIgnoreCase(manufacturer, modelNumber)) {
            throw new BusinessException("Model " + manufacturer + " " + modelNumber + " already exists");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        EquipmentModel model = new EquipmentModel();
        model.setModelId(String.format(InventoryConstants.MODEL_ID_FORMAT, modelRepository.getNextModelNumber()));
        model.setCreatedAt(now);
        copyRequestIntoModel(request, category, model);
        modelRepository.save(model);

        auditLogSender.sendAudit(AuditAction.MODEL_CREATED, InventoryConstants.AUDIT_ENTITY_MODEL,
                model.getModelId(), "Created model " + model.getEquipmentName() + " (" + manufacturer + " " + modelNumber + ")");
        return toResponseWithCount(model);
    }

    @Transactional
    public ModelResponse updateModel(String modelId, ModelRequest request) {
        EquipmentModel model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Model", modelId));

        // The category must be active only when the model is moved to another category.
        EquipmentCategory category = model.getCategory();
        boolean categoryChanged = !category.getCategoryId().equals(request.getCategoryId());
        if (categoryChanged) {
            category = findActiveCategory(request.getCategoryId());
        }

        String manufacturer = request.getManufacturer().trim();
        String modelNumber = request.getModelNumber().trim();
        if (modelRepository.existsByManufacturerIgnoreCaseAndModelNumberIgnoreCaseAndModelIdNot(
                manufacturer, modelNumber, modelId)) {
            throw new BusinessException("Model " + manufacturer + " " + modelNumber + " already exists");
        }

        copyRequestIntoModel(request, category, model);
        modelRepository.save(model);

        auditLogSender.sendAudit(AuditAction.MODEL_UPDATED, InventoryConstants.AUDIT_ENTITY_MODEL,
                modelId, "Updated model " + model.getEquipmentName());
        return toResponseWithCount(model);
    }

    private EquipmentCategory findActiveCategory(String categoryId) {
        EquipmentCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException("Category not found: " + categoryId));
        if (category.getStatus() != RecordStatus.ACTIVE) {
            throw new BusinessException("Category " + categoryId + " is not active");
        }
        return category;
    }

    private void copyRequestIntoModel(ModelRequest request, EquipmentCategory category, EquipmentModel model) {
        model.setCategory(category);
        model.setEquipmentName(request.getEquipmentName().trim());
        model.setManufacturer(request.getManufacturer().trim());
        model.setModelNumber(request.getModelNumber().trim());
        model.setDescription(request.getDescription());
        model.setSpecifications(request.getSpecifications());
        model.setDefaultLifespanYears(request.getDefaultLifespanYears());
        model.setDefaultMaintenanceIntervalDays(request.getDefaultMaintenanceIntervalDays());
        model.setDefaultCalibrationIntervalDays(request.getDefaultCalibrationIntervalDays());
        if (request.getStatus() == null) {
            model.setStatus(RecordStatus.ACTIVE);
        } else {
            model.setStatus(request.getStatus());
        }
        model.setUpdatedAt(LocalDateTime.now(clock));
    }

    private ModelResponse toResponseWithCount(EquipmentModel model) {
        long assetCount = assetRepository.countByModelModelId(model.getModelId());
        return ModelMapper.toModelResponse(model, assetCount);
    }
}
