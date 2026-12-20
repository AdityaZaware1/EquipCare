package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.RegisterAssetsRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.EquipmentModel;
import com.equipcare.inventory.entity.Expense;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.CostCenter;
import com.equipcare.inventory.enums.CustodyStatus;
import com.equipcare.inventory.enums.ExpenseType;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.OwnershipType;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.RecordStatus;
import com.equipcare.inventory.enums.SanitizationStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.equipcare.inventory.repository.EquipmentModelRepository;
import com.equipcare.inventory.repository.ExpenseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Registers a batch of new equipment (port of Engine.registerEquipmentBatch in shared/core.js).
 *
 * Everything (assets, history rows, expense rows) is saved in ONE database transaction:
 * if any unit fails, nothing of the batch is saved.
 */
@Service
public class AssetRegistrationService {

    private final EquipmentAssetRepository assetRepository;
    private final EquipmentModelRepository modelRepository;
    private final ExpenseRepository expenseRepository;
    private final AssetHistoryRecorder historyRecorder;
    private final AssetReadinessService readinessService;
    private final AssetQueryService assetQueryService;
    private final OrgLookupService orgLookupService;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final int maxBatchSize;
    private final int defaultWarrantyDays;
    private final String defaultHospitalLocation;
    private final String defaultCentralLocation;
    private final String currency;

    public AssetRegistrationService(EquipmentAssetRepository assetRepository,
                                    EquipmentModelRepository modelRepository,
                                    ExpenseRepository expenseRepository,
                                    AssetHistoryRecorder historyRecorder,
                                    AssetReadinessService readinessService,
                                    AssetQueryService assetQueryService,
                                    OrgLookupService orgLookupService,
                                    AuditLogSender auditLogSender,
                                    NotificationSender notificationSender,
                                    Clock clock,
                                    @Value("${app.registration.max-batch-size}") int maxBatchSize,
                                    @Value("${app.registration.default-warranty-days}") int defaultWarrantyDays,
                                    @Value("${app.registration.default-hospital-location}") String defaultHospitalLocation,
                                    @Value("${app.registration.default-central-location}") String defaultCentralLocation,
                                    @Value("${app.currency}") String currency) {
        this.assetRepository = assetRepository;
        this.modelRepository = modelRepository;
        this.expenseRepository = expenseRepository;
        this.historyRecorder = historyRecorder;
        this.readinessService = readinessService;
        this.assetQueryService = assetQueryService;
        this.orgLookupService = orgLookupService;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.maxBatchSize = maxBatchSize;
        this.defaultWarrantyDays = defaultWarrantyDays;
        this.defaultHospitalLocation = defaultHospitalLocation;
        this.defaultCentralLocation = defaultCentralLocation;
        this.currency = currency;
    }

    @Transactional
    public List<AssetResponse> registerBatch(RegisterAssetsRequest request) {
        // 1. Check everything first, so we never save half a batch.
        EquipmentModel model = findActiveModel(request.getModelId());
        int quantity = request.getQuantity();
        checkQuantity(quantity);
        String hospitalId = normalizeHospitalId(request.getHospitalId());
        checkPoolAndHospital(request.getPoolType(), hospitalId);
        List<String> serialNumbers = checkSerialNumbers(request.getSerialNumbers(), quantity);
        checkConditions(request.getConditions(), quantity);
        InitialAssetState initialState = decideInitialState(request, model);

        // 2. Save each unit with its history row (and expense row when it has a cost).
        List<EquipmentAsset> savedAssets = new ArrayList<>();
        for (int index = 0; index < quantity; index++) {
            EquipmentAsset asset = buildAsset(request, model, hospitalId, initialState,
                    serialNumbers.get(index), request.getConditions().get(index));
            assetRepository.save(asset);
            recordRegistrationHistory(asset);
            recordAcquisitionExpense(asset);
            savedAssets.add(asset);
        }

        // 3. Tell the audit log and the right teams (failures here never undo the registration).
        // Every unit of a batch has the same checks, so the first unit's status is the batch status.
        OperationalStatus batchStatus = savedAssets.get(0).getOperationalStatus();
        sendAuditAndNotification(model, request.getPoolType(), savedAssets, batchStatus);

        return assetQueryService.toResponses(savedAssets);
    }

    // ------------------------------------------------------------------
    // Checks
    // ------------------------------------------------------------------

    private EquipmentModel findActiveModel(String modelId) {
        EquipmentModel model = modelRepository.findById(modelId)
                .orElseThrow(() -> new BusinessException("Model not found: " + modelId));
        if (model.getStatus() != RecordStatus.ACTIVE) {
            throw new BusinessException("Model " + modelId + " is not active");
        }
        return model;
    }

    private void checkQuantity(int quantity) {
        if (quantity < 1 || quantity > maxBatchSize) {
            throw new BusinessException("Quantity must be between 1 and " + maxBatchSize);
        }
    }

    /** FIXED_RESERVE needs a hospital, and a given hospital must exist and be active. */
    private void checkPoolAndHospital(PoolType poolType, String hospitalId) {
        if (poolType == PoolType.FIXED_RESERVE && hospitalId == null) {
            throw new BusinessException("A hospital is required for Fixed Reserve equipment");
        }
        if (hospitalId != null) {
            orgLookupService.checkHospitalIsActive(hospitalId);
        }
    }

    /**
     * One serial number per unit, none empty, none repeated in the batch or already in the database.
     * Upper/lower case does not matter ("sn-1" = "SN-1"). Returns the trimmed serial numbers.
     */
    private List<String> checkSerialNumbers(List<String> serialNumbers, int quantity) {
        if (serialNumbers.size() != quantity) {
            throw new BusinessException("Please enter exactly " + quantity + " serial numbers");
        }

        List<String> trimmedSerialNumbers = new ArrayList<>();
        Set<String> seenInBatch = new HashSet<>();
        for (String serialNumber : serialNumbers) {
            if (serialNumber == null || serialNumber.isBlank()) {
                throw new BusinessException("Every unit needs a serial number");
            }
            String trimmed = serialNumber.trim();
            String lowerCase = trimmed.toLowerCase(Locale.ROOT);
            if (!seenInBatch.add(lowerCase)) {
                throw new BusinessException("Serial number " + trimmed + " is repeated in this batch");
            }
            if (assetRepository.existsBySerialNumberIgnoreCase(trimmed)) {
                throw new BusinessException("Serial number " + trimmed + " already exists");
            }
            trimmedSerialNumbers.add(trimmed);
        }
        return trimmedSerialNumbers;
    }

    private void checkConditions(List<AssetCondition> conditions, int quantity) {
        if (conditions.size() != quantity) {
            throw new BusinessException("Please choose a condition for each of the " + quantity + " units");
        }
        for (AssetCondition condition : conditions) {
            if (condition == null) {
                throw new BusinessException("Please choose a condition for every unit");
            }
        }
    }

    // ------------------------------------------------------------------
    // Starting statuses
    // ------------------------------------------------------------------

    /**
     * Starting check statuses and intervals of the batch.
     * The operational status is NOT decided here: buildAsset asks AssetReadinessService
     * (the one place for that rule) once the checks are set on the asset.
     */
    private InitialAssetState decideInitialState(RegisterAssetsRequest request, EquipmentModel model) {
        InspectionStatus inspectionStatus = decideInspectionStatus(request);
        CalibrationStatus calibrationStatus = decideCalibrationStatus(request);

        MaintenanceStatus maintenanceStatus = MaintenanceStatus.NOT_REQUIRED;
        if (request.isMaintenanceRequired()) {
            maintenanceStatus = MaintenanceStatus.CLEARED;
        }

        Integer maintenanceInterval = chooseInterval(request.getMaintenanceIntervalDays(),
                model.getDefaultMaintenanceIntervalDays());
        Integer calibrationInterval = chooseInterval(request.getCalibrationIntervalDays(),
                model.getDefaultCalibrationIntervalDays());
        if (request.isMaintenanceRequired() && maintenanceInterval == null) {
            throw new BusinessException("Maintenance interval must be at least 1 day");
        }
        if (request.isCalibrationRequired() && calibrationInterval == null) {
            throw new BusinessException("Calibration interval must be at least 1 day");
        }

        return new InitialAssetState(maintenanceStatus, calibrationStatus,
                inspectionStatus, maintenanceInterval, calibrationInterval);
    }

    private InspectionStatus decideInspectionStatus(RegisterAssetsRequest request) {
        if (!request.isInspectionRequired()) {
            return InspectionStatus.NOT_REQUIRED;
        }
        InspectionStatus initialStatus = request.getInitialInspectionStatus();
        if (initialStatus == null) {
            return InspectionStatus.PENDING;
        }
        if (initialStatus == InspectionStatus.NOT_REQUIRED) {
            throw new BusinessException("Inspection is required, so its status cannot be NOT_REQUIRED");
        }
        return initialStatus;
    }

    private CalibrationStatus decideCalibrationStatus(RegisterAssetsRequest request) {
        if (!request.isCalibrationRequired()) {
            return CalibrationStatus.NOT_REQUIRED;
        }
        CalibrationStatus initialStatus = request.getInitialCalibrationStatus();
        if (initialStatus == null) {
            return CalibrationStatus.PENDING;
        }
        if (initialStatus == CalibrationStatus.NOT_REQUIRED) {
            throw new BusinessException("Calibration is required, so its status cannot be NOT_REQUIRED");
        }
        return initialStatus;
    }

    /** The interval typed in the form, else the model's default. Null when neither is at least 1 day. */
    private Integer chooseInterval(Integer requestedDays, Integer modelDefaultDays) {
        if (requestedDays != null && requestedDays >= 1) {
            return requestedDays;
        }
        if (modelDefaultDays != null && modelDefaultDays >= 1) {
            return modelDefaultDays;
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Building and saving
    // ------------------------------------------------------------------

    private EquipmentAsset buildAsset(RegisterAssetsRequest request,
                                      EquipmentModel model,
                                      String hospitalId,
                                      InitialAssetState initialState,
                                      String serialNumber,
                                      AssetCondition condition) {
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);
        PoolType poolType = request.getPoolType();

        EquipmentAsset asset = new EquipmentAsset();
        asset.setAssetId(nextAssetId(model));
        asset.setModel(model);
        asset.setSerialNumber(serialNumber);
        asset.setOwnershipType(OwnershipType.CENTRAL_ORGANIZATION);
        asset.setCurrentHospitalId(hospitalId);
        asset.setLocationLabel(chooseLocationLabel(request.getLocationLabel(), hospitalId));
        asset.setPoolType(poolType);
        if (poolType == PoolType.FIXED_RESERVE) {
            asset.setDesignatedReserveHospitalId(hospitalId);
        }
        asset.setCustodyStatus(hospitalId == null ? CustodyStatus.CENTRAL_WAREHOUSE : CustodyStatus.HOSPITAL_CUSTODY);
        asset.setAssetCondition(condition);
        asset.setSanitizationStatus(SanitizationStatus.CERTIFIED_CLEAN);

        // Statuses and check dates
        asset.setMaintenanceStatus(initialState.getMaintenanceStatus());
        asset.setCalibrationStatus(initialState.getCalibrationStatus());
        asset.setInspectionStatus(initialState.getInspectionStatus());
        asset.setMaintenanceRequired(request.isMaintenanceRequired());
        asset.setCalibrationRequired(request.isCalibrationRequired());
        asset.setInspectionRequired(request.isInspectionRequired());
        asset.setMaintenanceIntervalDays(initialState.getMaintenanceIntervalDays());
        asset.setCalibrationIntervalDays(initialState.getCalibrationIntervalDays());
        setCheckDates(asset, initialState, today);
        // Start as AVAILABLE, then let the one readiness rule decide (for example INSPECTION_PENDING).
        asset.setOperationalStatus(OperationalStatus.AVAILABLE);
        readinessService.recomputeOperationalStatus(asset);

        // Purchase details
        LocalDate purchaseDate = request.getPurchaseDate() == null ? today : request.getPurchaseDate();
        asset.setPurchaseDate(purchaseDate);
        asset.setPurchaseCost(request.getPurchaseCost() == null ? BigDecimal.ZERO : request.getPurchaseCost());
        asset.setSupplierName(textOrDefault(request.getSupplierName(), model.getManufacturer()));
        asset.setWarrantyExpiryDate(request.getWarrantyExpiryDate() == null
                ? purchaseDate.plusDays(defaultWarrantyDays)
                : request.getWarrantyExpiryDate());
        asset.setInvoiceReference(textOrDefault(request.getInvoiceReference(), null));

        asset.setCreatedBy(CurrentUserHelper.getCurrentUser().getUserId());
        asset.setCreatedAt(now);
        asset.setUpdatedAt(now);
        return asset;
    }

    /** "Last" dates = today when a check was done at registration; "next" dates = today + interval. */
    private void setCheckDates(EquipmentAsset asset, InitialAssetState initialState, LocalDate today) {
        if (asset.isMaintenanceRequired()) {
            asset.setLastMaintenanceDate(today);
            asset.setNextMaintenanceDate(today.plusDays(initialState.getMaintenanceIntervalDays()));
        }
        if (asset.isCalibrationRequired() && initialState.getCalibrationStatus() == CalibrationStatus.VALID) {
            asset.setLastCalibrationDate(today);
            asset.setNextCalibrationDate(today.plusDays(initialState.getCalibrationIntervalDays()));
        }
        InspectionStatus inspectionStatus = initialState.getInspectionStatus();
        if (inspectionStatus == InspectionStatus.PASSED || inspectionStatus == InspectionStatus.FAILED) {
            asset.setLastInspectionDate(today);
        }
    }

    /** EQ-{category code}-{next number}, for example EQ-VNT-000013. */
    private String nextAssetId(EquipmentModel model) {
        String categoryCode = model.getCategory().getCategoryCode();
        return String.format(InventoryConstants.ASSET_ID_FORMAT, categoryCode, assetRepository.getNextAssetNumber());
    }

    private void recordRegistrationHistory(EquipmentAsset asset) {
        String place = asset.getCurrentHospitalId() == null ? defaultCentralLocation : asset.getCurrentHospitalId();
        String notes = "Registered (" + asset.getPoolType() + ") at " + place
                + " [" + asset.getOperationalStatus() + "]";
        historyRecorder.record(asset.getAssetId(), AssetEventType.ASSET_REGISTERED,
                null, asset.getCurrentHospitalId(), asset.getInvoiceReference(), notes);
    }

    /** Buying a unit is a central capital expense. No expense row when the cost is 0. */
    private void recordAcquisitionExpense(EquipmentAsset asset) {
        if (asset.getPurchaseCost().compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        Expense expense = new Expense();
        expense.setExpenseId(String.format(InventoryConstants.EXPENSE_ID_FORMAT, expenseRepository.getNextExpenseNumber()));
        expense.setExpenseType(ExpenseType.ACQUISITION);
        expense.setCostCenter(CostCenter.CENTRAL_CAPEX);
        expense.setAssetId(asset.getAssetId());
        expense.setAmount(asset.getPurchaseCost());
        expense.setCurrency(currency);
        expense.setExpenseDate(asset.getPurchaseDate());
        expense.setDescription("Central acquisition - " + asset.getModel().getEquipmentName()
                + " (" + asset.getAssetId() + ")");
        expense.setCreatedAt(LocalDateTime.now(clock));
        expenseRepository.save(expense);
    }

    /** One audit entry for the batch, and one notification (Maintenance too when units wait for checks). */
    private void sendAuditAndNotification(EquipmentModel model,
                                          PoolType poolType,
                                          List<EquipmentAsset> savedAssets,
                                          OperationalStatus operationalStatus) {
        List<String> assetIds = new ArrayList<>();
        for (EquipmentAsset asset : savedAssets) {
            assetIds.add(asset.getAssetId());
        }
        int quantity = savedAssets.size();
        String firstAssetId = assetIds.get(0);

        auditLogSender.sendAudit(AuditAction.EQUIPMENT_REGISTERED, InventoryConstants.AUDIT_ENTITY_ASSET,
                firstAssetId, "Registered " + quantity + "x " + model.getEquipmentName()
                        + " under " + poolType + ": " + String.join(", ", assetIds));

        String title = "Registered " + quantity + "x " + model.getEquipmentName();
        if (operationalStatus == OperationalStatus.AVAILABLE) {
            notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER), AlertSeverity.INFO, title,
                    quantity + " unit(s) added to " + poolType + ".",
                    InventoryConstants.LINK_INVENTORY_EQUIPMENT, firstAssetId);
        } else {
            notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER, RoleConstants.MAINTENANCE),
                    AlertSeverity.WARNING, title,
                    quantity + " unit(s) registered with status " + operationalStatus + " and waiting for checks.",
                    InventoryConstants.LINK_MAINTENANCE_QUEUE, firstAssetId);
        }
    }

    // ------------------------------------------------------------------
    // Small helpers
    // ------------------------------------------------------------------

    /** null, "" and "CENTRAL" all mean the central warehouse (stored as NULL). */
    private String normalizeHospitalId(String hospitalId) {
        if (hospitalId == null || hospitalId.isBlank()) {
            return null;
        }
        if (InventoryConstants.CENTRAL_WAREHOUSE_FILTER.equalsIgnoreCase(hospitalId.trim())) {
            return null;
        }
        return hospitalId.trim();
    }

    private String chooseLocationLabel(String requestedLabel, String hospitalId) {
        if (hospitalId == null) {
            return textOrDefault(requestedLabel, defaultCentralLocation);
        }
        return textOrDefault(requestedLabel, defaultHospitalLocation);
    }

    private String textOrDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }
}
