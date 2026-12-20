package com.equipcare.inventory.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.ReserveRequest;
import com.equipcare.inventory.dto.ReserveResponse;
import com.equipcare.inventory.entity.EquipmentCategory;
import com.equipcare.inventory.entity.EquipmentModel;
import com.equipcare.inventory.entity.HospitalReserve;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.RecordStatus;
import com.equipcare.inventory.mapper.ReserveMapper;
import com.equipcare.inventory.repository.EquipmentCategoryRepository;
import com.equipcare.inventory.repository.EquipmentModelRepository;
import com.equipcare.inventory.repository.HospitalReserveRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Hospital reserve rules ("HOSP-001 must always keep 2 ventilators"), with their live evaluation.
 */
@Service
public class ReserveService {

    private final HospitalReserveRepository reserveRepository;
    private final EquipmentCategoryRepository categoryRepository;
    private final EquipmentModelRepository modelRepository;
    private final ReserveEvaluator reserveEvaluator;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final OrgLookupService orgLookupService;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public ReserveService(HospitalReserveRepository reserveRepository,
                          EquipmentCategoryRepository categoryRepository,
                          EquipmentModelRepository modelRepository,
                          ReserveEvaluator reserveEvaluator,
                          HospitalAccessGuard hospitalAccessGuard,
                          OrgLookupService orgLookupService,
                          AuditLogSender auditLogSender,
                          Clock clock) {
        this.reserveRepository = reserveRepository;
        this.categoryRepository = categoryRepository;
        this.modelRepository = modelRepository;
        this.reserveEvaluator = reserveEvaluator;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.orgLookupService = orgLookupService;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    /** All rules, or one hospital's rules. A Hospital Manager always gets only their own hospital. */
    @Transactional(readOnly = true)
    public List<ReserveResponse> listReserves(String requestedHospitalId) {
        String hospitalId = hospitalAccessGuard.resolveHospitalFilter(emptyToNull(requestedHospitalId));

        List<HospitalReserve> reserves;
        if (hospitalId == null) {
            reserves = reserveRepository.findAllByOrderByReserveIdAsc();
        } else {
            reserves = reserveRepository.findByHospitalIdOrderByReserveIdAsc(hospitalId);
        }

        List<ReserveResponse> reserveResponses = new ArrayList<>();
        for (HospitalReserve reserve : reserves) {
            reserveResponses.add(ReserveMapper.toReserveResponse(reserve, reserveEvaluator.evaluate(reserve)));
        }
        return reserveResponses;
    }

    /** Creates a rule with the next RES-xxx id. approvedBy = the logged-in Inventory Manager. */
    @Transactional
    public ReserveResponse createReserve(ReserveRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        HospitalReserve reserve = new HospitalReserve();
        reserve.setReserveId(String.format(InventoryConstants.RESERVE_ID_FORMAT, reserveRepository.getNextReserveNumber()));
        reserve.setCreatedAt(now);
        copyRequestIntoReserve(request, reserve);
        reserveRepository.save(reserve);

        auditLogSender.sendAudit(AuditAction.RESERVE_CREATED, InventoryConstants.AUDIT_ENTITY_RESERVE,
                reserve.getReserveId(), describe(reserve));
        return ReserveMapper.toReserveResponse(reserve, reserveEvaluator.evaluate(reserve));
    }

    @Transactional
    public ReserveResponse updateReserve(String reserveId, ReserveRequest request) {
        HospitalReserve reserve = reserveRepository.findById(reserveId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserve", reserveId));
        copyRequestIntoReserve(request, reserve);
        reserveRepository.save(reserve);

        auditLogSender.sendAudit(AuditAction.RESERVE_UPDATED, InventoryConstants.AUDIT_ENTITY_RESERVE,
                reserveId, describe(reserve));
        return ReserveMapper.toReserveResponse(reserve, reserveEvaluator.evaluate(reserve));
    }

    /** Checks the request (hospital active, category exists, model belongs to it) and copies it in. */
    private void copyRequestIntoReserve(ReserveRequest request, HospitalReserve reserve) {
        String hospitalId = request.getHospitalId().trim();
        orgLookupService.checkHospitalIsActive(hospitalId);

        EquipmentCategory category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new BusinessException("Category not found: " + request.getCategoryId()));
        EquipmentModel model = findModelOfCategory(emptyToNull(request.getModelId()), category);

        reserve.setHospitalId(hospitalId);
        reserve.setCategory(category);
        reserve.setModel(model);
        reserve.setMinimumQuantity(request.getMinimumQuantity());
        reserve.setReservePercentage(request.getReservePercentage());
        reserve.setCriticality(request.getCriticality());
        reserve.setEffectiveDate(request.getEffectiveDate() == null ? LocalDate.now(clock) : request.getEffectiveDate());
        reserve.setStatus(request.getStatus() == null ? RecordStatus.ACTIVE : request.getStatus());
        reserve.setApprovedBy(CurrentUserHelper.getCurrentUser().getUserId());
        reserve.setUpdatedAt(LocalDateTime.now(clock));
    }

    /** null modelId = rule for the whole category. Otherwise the model must exist and be in that category. */
    private EquipmentModel findModelOfCategory(String modelId, EquipmentCategory category) {
        if (modelId == null) {
            return null;
        }
        EquipmentModel model = modelRepository.findById(modelId)
                .orElseThrow(() -> new BusinessException("Model not found: " + modelId));
        if (!model.getCategory().getCategoryId().equals(category.getCategoryId())) {
            throw new BusinessException("Model " + modelId + " does not belong to category " + category.getCategoryId());
        }
        return model;
    }

    private String describe(HospitalReserve reserve) {
        return "Reserve " + reserve.getReserveId() + " for " + reserve.getHospitalId() + ": "
                + reserve.getCategory().getCategoryName() + ", minimum " + reserve.getMinimumQuantity()
                + ", " + reserve.getReservePercentage() + "%";
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
