package com.equipcare.inventory.service;

import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.EquipmentModel;
import com.equipcare.inventory.entity.HospitalReserve;
import com.equipcare.inventory.enums.RecordStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.equipcare.inventory.repository.HospitalReserveRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Works out how many units of one model a hospital may give to another hospital
 * without going below its reserve floor. Reuses ReserveEvaluator (Phase 2), so the
 * numbers are exactly the ones shown on the reserves page.
 *
 * Rules that apply: ACTIVE rules of that hospital for the model's category,
 * either for the whole category or for that exact model. When several apply, the strictest wins.
 */
@Component
public class ReserveHeadroomCalculator {

    private final HospitalReserveRepository reserveRepository;
    private final EquipmentAssetRepository assetRepository;
    private final ReserveEvaluator reserveEvaluator;

    public ReserveHeadroomCalculator(HospitalReserveRepository reserveRepository,
                                     EquipmentAssetRepository assetRepository,
                                     ReserveEvaluator reserveEvaluator) {
        this.reserveRepository = reserveRepository;
        this.assetRepository = assetRepository;
        this.reserveEvaluator = reserveEvaluator;
    }

    /** @param hospitalId null = central warehouse, which has no reserve floor. */
    public ReserveHeadroom calculate(String hospitalId, EquipmentModel model) {
        if (hospitalId == null) {
            return ReserveHeadroom.noRule();
        }

        List<HospitalReserve> activeRules =
                reserveRepository.findByHospitalIdAndStatusOrderByReserveIdAsc(hospitalId, RecordStatus.ACTIVE);
        List<EquipmentAsset> hospitalAssets = assetRepository.findByCurrentHospitalIdOrderByAssetIdAsc(hospitalId);

        ReserveHeadroom strictest = ReserveHeadroom.noRule();
        for (HospitalReserve rule : activeRules) {
            if (!ruleCoversModel(rule, model)) {
                continue;
            }
            ReserveEvaluation evaluation = reserveEvaluator.evaluate(rule, hospitalAssets);
            int headroom = Math.max(0, evaluation.getUsableCount() - evaluation.getRequiredMinimum());
            if (!strictest.isRuleFound() || headroom < strictest.getHeadroom()) {
                strictest = new ReserveHeadroom(true, headroom, evaluation.getUsableCount(), evaluation.getRequiredMinimum());
            }
        }
        return strictest;
    }

    /** Same category, and either no model on the rule (whole category) or the same model. */
    private boolean ruleCoversModel(HospitalReserve rule, EquipmentModel model) {
        String modelCategoryId = model.getCategory().getCategoryId();
        if (!rule.getCategory().getCategoryId().equals(modelCategoryId)) {
            return false;
        }
        if (rule.getModel() == null) {
            return true;
        }
        return rule.getModel().getModelId().equals(model.getModelId());
    }
}
