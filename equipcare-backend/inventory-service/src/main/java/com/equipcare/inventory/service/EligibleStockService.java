package com.equipcare.inventory.service;

import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.EligibleStockResponse;
import com.equipcare.inventory.dto.EligibleStockSource;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.EquipmentRequest;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * "Where can we find units for this request?" Port of Engine.searchEligibleStockForRequest (shared/core.js).
 *
 * Looks at every unit of the requested MODEL that is eligible and not already at the requesting hospital,
 * groups them by source (central warehouse or hospital), and tells per source how many may be taken
 * without breaking that hospital's reserve (safeMaxPick).
 */
@Service
public class EligibleStockService {

    /** Distance of the central warehouse from itself. */
    private static final int CENTRAL_DISTANCE_KM = 0;

    private final EquipmentRequestService requestService;
    private final EquipmentAssetRepository assetRepository;
    private final EligibilityService eligibilityService;
    private final ReserveHeadroomCalculator headroomCalculator;
    private final AssetQueryService assetQueryService;
    private final OrgLookupService orgLookupService;

    public EligibleStockService(EquipmentRequestService requestService,
                                EquipmentAssetRepository assetRepository,
                                EligibilityService eligibilityService,
                                ReserveHeadroomCalculator headroomCalculator,
                                AssetQueryService assetQueryService,
                                OrgLookupService orgLookupService) {
        this.requestService = requestService;
        this.assetRepository = assetRepository;
        this.eligibilityService = eligibilityService;
        this.headroomCalculator = headroomCalculator;
        this.assetQueryService = assetQueryService;
        this.orgLookupService = orgLookupService;
    }

    @Transactional(readOnly = true)
    public EligibleStockResponse findEligibleStock(String requestId) {
        EquipmentRequest request = requestService.findRequest(requestId);
        Map<String, HospitalSummary> hospitalsById = orgLookupService.getHospitalsByIdOrEmpty();
        Map<String, List<EquipmentAsset>> assetsBySource = groupEligibleAssetsBySource(request, hospitalsById);

        List<EligibleStockSource> sources = new ArrayList<>();
        int totalEligible = 0;
        for (Map.Entry<String, List<EquipmentAsset>> entry : assetsBySource.entrySet()) {
            sources.add(buildSource(entry.getKey(), entry.getValue(), request, hospitalsById));
            totalEligible = totalEligible + entry.getValue().size();
        }
        sources.sort(this::compareSources);

        return EligibleStockResponse.builder()
                .requestId(requestId)
                .remainingQuantity(request.getRemainingQuantity())
                .totalEligible(totalEligible)
                .sources(sources)
                .build();
    }

    /** Key = source hospital id (null = central warehouse). Only places with at least one eligible unit. */
    private Map<String, List<EquipmentAsset>> groupEligibleAssetsBySource(EquipmentRequest request,
                                                                          Map<String, HospitalSummary> hospitalsById) {
        Map<String, List<EquipmentAsset>> assetsBySource = new LinkedHashMap<>();
        String modelId = request.getModel().getModelId();

        for (EquipmentAsset asset : assetRepository.findByModelModelIdOrderByAssetIdAsc(modelId)) {
            if (Objects.equals(asset.getCurrentHospitalId(), request.getHospitalId())) {
                continue;
            }
            if (!eligibilityService.check(asset, hospitalsById).isEligible()) {
                continue;
            }
            String sourceHospitalId = asset.getCurrentHospitalId();
            if (!assetsBySource.containsKey(sourceHospitalId)) {
                assetsBySource.put(sourceHospitalId, new ArrayList<>());
            }
            assetsBySource.get(sourceHospitalId).add(asset);
        }
        return assetsBySource;
    }

    private EligibleStockSource buildSource(String sourceHospitalId,
                                            List<EquipmentAsset> assets,
                                            EquipmentRequest request,
                                            Map<String, HospitalSummary> hospitalsById) {
        ReserveHeadroom headroom = headroomCalculator.calculate(sourceHospitalId, request.getModel());

        List<AssetResponse> assetResponses = new ArrayList<>();
        for (EquipmentAsset asset : assets) {
            assetResponses.add(assetQueryService.toResponse(asset, hospitalsById));
        }

        return EligibleStockSource.builder()
                .sourceHospitalId(sourceHospitalId)
                .distanceKm(findDistanceKm(sourceHospitalId, hospitalsById))
                .safeMaxPick(headroom.limitPick(assets.size()))
                .reserveNote(headroom.toNote())
                .assets(assetResponses)
                .build();
    }

    /** 0 for the central warehouse, the hospital's distance from org-service, or null when unknown. */
    private Integer findDistanceKm(String sourceHospitalId, Map<String, HospitalSummary> hospitalsById) {
        if (sourceHospitalId == null) {
            return CENTRAL_DISTANCE_KM;
        }
        HospitalSummary hospital = hospitalsById.get(sourceHospitalId);
        if (hospital == null) {
            return null;
        }
        return hospital.getDistanceFromCentralKm();
    }

    /** Central warehouse first, then nearest hospital first (unknown distance last), then by hospital id. */
    private int compareSources(EligibleStockSource first, EligibleStockSource second) {
        boolean firstIsCentral = first.getSourceHospitalId() == null;
        boolean secondIsCentral = second.getSourceHospitalId() == null;
        if (firstIsCentral != secondIsCentral) {
            return firstIsCentral ? -1 : 1;
        }
        if (firstIsCentral) {
            return 0;
        }

        int firstDistance = distanceOrMax(first.getDistanceKm());
        int secondDistance = distanceOrMax(second.getDistanceKm());
        if (firstDistance != secondDistance) {
            return Integer.compare(firstDistance, secondDistance);
        }
        return first.getSourceHospitalId().compareTo(second.getSourceHospitalId());
    }

    private int distanceOrMax(Integer distanceKm) {
        if (distanceKm == null) {
            return Integer.MAX_VALUE;
        }
        return distanceKm;
    }
}
