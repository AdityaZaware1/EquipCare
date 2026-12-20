package com.equipcare.inventory.service;

import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.AssetFilter;
import com.equipcare.inventory.dto.AssetHistoryResponse;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.EligibilityResponse;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.entity.AssetHistory;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.mapper.AssetMapper;
import com.equipcare.inventory.repository.AssetHistoryRepository;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reading assets: the filtered list, one asset, and its history.
 * Hospital Managers are limited to their own hospital (HospitalAccessGuard).
 */
@Service
public class AssetQueryService {

    private final EquipmentAssetRepository assetRepository;
    private final AssetHistoryRepository assetHistoryRepository;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AssetReadinessRules readinessRules;
    private final EligibilityService eligibilityService;
    private final OrgLookupService orgLookupService;

    public AssetQueryService(EquipmentAssetRepository assetRepository,
                             AssetHistoryRepository assetHistoryRepository,
                             HospitalAccessGuard hospitalAccessGuard,
                             AssetReadinessRules readinessRules,
                             EligibilityService eligibilityService,
                             OrgLookupService orgLookupService) {
        this.assetRepository = assetRepository;
        this.assetHistoryRepository = assetHistoryRepository;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.readinessRules = readinessRules;
        this.eligibilityService = eligibilityService;
        this.orgLookupService = orgLookupService;
    }

    /**
     * The asset list with optional filters.
     * The hospital filter is done by the database; the other filters are simple Java checks,
     * which is fast enough for a hospital group's inventory and much easier to read.
     */
    @Transactional(readOnly = true)
    public List<AssetResponse> listAssets(AssetFilter filter) {
        String hospitalFilter = hospitalAccessGuard.resolveHospitalFilter(emptyToNull(filter.getHospitalId()));
        List<EquipmentAsset> assets = loadAssetsForHospital(hospitalFilter);

        List<EquipmentAsset> matchingAssets = new ArrayList<>();
        for (EquipmentAsset asset : assets) {
            if (matchesFilter(asset, filter)) {
                matchingAssets.add(asset);
            }
        }
        return toResponses(matchingAssets);
    }

    @Transactional(readOnly = true)
    public AssetResponse getAsset(String assetId) {
        EquipmentAsset asset = findAsset(assetId);
        hospitalAccessGuard.checkCanAccessAsset(asset);
        return toResponse(asset);
    }

    /** The asset's history, newest first. */
    @Transactional(readOnly = true)
    public List<AssetHistoryResponse> getAssetHistory(String assetId) {
        EquipmentAsset asset = findAsset(assetId);
        hospitalAccessGuard.checkCanAccessAsset(asset);

        List<AssetHistoryResponse> historyResponses = new ArrayList<>();
        for (AssetHistory history : assetHistoryRepository.findByAssetIdOrderByEventAtDescHistoryIdDesc(assetId)) {
            historyResponses.add(AssetMapper.toHistoryResponse(history));
        }
        return historyResponses;
    }

    /** Finds an asset or answers 404. Used by the other asset services too. */
    public EquipmentAsset findAsset(String assetId) {
        return assetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset", assetId));
    }

    /** Builds the JSON object for React, including the "maintenanceBlocked" flag and the eligibility. */
    public AssetResponse toResponse(EquipmentAsset asset) {
        return toResponse(asset, orgLookupService.getHospitalsByIdOrEmpty());
    }

    /** Same, with the hospitals already loaded (asks org-service only once for a whole list). */
    public AssetResponse toResponse(EquipmentAsset asset, Map<String, HospitalSummary> hospitalsById) {
        EligibilityResponse eligibility = eligibilityService.check(asset, hospitalsById);
        return AssetMapper.toAssetResponse(asset, readinessRules.isMaintenanceBlocked(asset), eligibility);
    }

    /** Builds the JSON objects for a list of assets. */
    public List<AssetResponse> toResponses(List<EquipmentAsset> assets) {
        Map<String, HospitalSummary> hospitalsById = orgLookupService.getHospitalsByIdOrEmpty();
        List<AssetResponse> assetResponses = new ArrayList<>();
        for (EquipmentAsset asset : assets) {
            assetResponses.add(toResponse(asset, hospitalsById));
        }
        return assetResponses;
    }

    /** null = all assets, "CENTRAL" = central warehouse, anything else = that hospital. */
    private List<EquipmentAsset> loadAssetsForHospital(String hospitalFilter) {
        if (hospitalFilter == null) {
            return assetRepository.findAllByOrderByAssetIdAsc();
        }
        if (InventoryConstants.CENTRAL_WAREHOUSE_FILTER.equalsIgnoreCase(hospitalFilter)) {
            return assetRepository.findByCurrentHospitalIdIsNullOrderByAssetIdAsc();
        }
        return assetRepository.findByCurrentHospitalIdOrderByAssetIdAsc(hospitalFilter);
    }

    /** True if the asset passes every filter that React filled in. */
    private boolean matchesFilter(EquipmentAsset asset, AssetFilter filter) {
        String categoryId = emptyToNull(filter.getCategoryId());
        if (categoryId != null && !categoryId.equals(asset.getModel().getCategory().getCategoryId())) {
            return false;
        }
        String modelId = emptyToNull(filter.getModelId());
        if (modelId != null && !modelId.equals(asset.getModel().getModelId())) {
            return false;
        }
        if (filter.getPoolType() != null && filter.getPoolType() != asset.getPoolType()) {
            return false;
        }
        if (filter.getOperationalStatus() != null && filter.getOperationalStatus() != asset.getOperationalStatus()) {
            return false;
        }
        if (filter.getCondition() != null && filter.getCondition() != asset.getAssetCondition()) {
            return false;
        }
        return matchesSearchText(asset, emptyToNull(filter.getSearch()));
    }

    /** Search in asset id, serial number and equipment name, ignoring upper/lower case. */
    private boolean matchesSearchText(EquipmentAsset asset, String search) {
        if (search == null) {
            return true;
        }
        String searchText = search.toLowerCase(Locale.ROOT);
        return containsIgnoreCase(asset.getAssetId(), searchText)
                || containsIgnoreCase(asset.getSerialNumber(), searchText)
                || containsIgnoreCase(asset.getModel().getEquipmentName(), searchText);
    }

    private boolean containsIgnoreCase(String value, String lowerCaseSearchText) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerCaseSearchText);
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
