package com.equipcare.org.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.validation.InputNormalizer;
import com.equipcare.org.constants.OrgConstants;
import com.equipcare.org.dto.HospitalRequest;
import com.equipcare.org.dto.HospitalResponse;
import com.equipcare.org.entity.Hospital;
import com.equipcare.org.enums.ActiveStatus;
import com.equipcare.org.enums.AuditAction;
import com.equipcare.org.mapper.HospitalMapper;
import com.equipcare.org.repository.HospitalRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Business rules for hospital branches: list, create, edit, activate/deactivate.
 */
@Service
public class HospitalService {

    private final HospitalRepository hospitalRepository;
    private final AuditLogService auditLogService;
    private final Clock clock;
    private final int defaultDistanceKm;

    public HospitalService(HospitalRepository hospitalRepository,
                           AuditLogService auditLogService,
                           Clock clock,
                           @Value("${app.hospital.default-distance-km}") int defaultDistanceKm) {
        this.hospitalRepository = hospitalRepository;
        this.auditLogService = auditLogService;
        this.clock = clock;
        this.defaultDistanceKm = defaultDistanceKm;
    }

    @Transactional(readOnly = true)
    public List<HospitalResponse> listHospitals() {
        List<HospitalResponse> responses = new ArrayList<>();
        for (Hospital hospital : hospitalRepository.findAllByOrderByHospitalIdAsc()) {
            responses.add(HospitalMapper.toHospitalResponse(hospital));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public HospitalResponse getHospital(String hospitalId) {
        return HospitalMapper.toHospitalResponse(findHospital(hospitalId));
    }

    /** Creates a hospital with the next HOSP-xxx id. The code must be unique. */
    @Transactional
    public HospitalResponse createHospital(HospitalRequest request) {
        String hospitalCode = request.getHospitalCode().trim().toUpperCase(Locale.ROOT);
        if (hospitalRepository.existsByHospitalCode(hospitalCode)) {
            throw new BusinessException(OrgConstants.DUPLICATE_HOSPITAL_CODE_MESSAGE);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        Hospital hospital = new Hospital();
        hospital.setHospitalId(String.format(OrgConstants.HOSPITAL_ID_FORMAT, hospitalRepository.getNextHospitalNumber()));
        hospital.setHospitalCode(hospitalCode);
        copyRequestFields(request, hospital);
        hospital.setStatus(ActiveStatus.ACTIVE);
        hospital.setCreatedAt(now);
        hospital.setUpdatedAt(now);
        hospitalRepository.save(hospital);

        auditLogService.recordOwnAction(AuditAction.HOSPITAL_CREATED, OrgConstants.ENTITY_HOSPITAL,
                hospital.getHospitalId(), "Created hospital " + hospital.getHospitalName() + " (" + hospitalCode + ")");
        return HospitalMapper.toHospitalResponse(hospital);
    }

    @Transactional
    public HospitalResponse updateHospital(String hospitalId, HospitalRequest request) {
        Hospital hospital = findHospital(hospitalId);

        String hospitalCode = request.getHospitalCode().trim().toUpperCase(Locale.ROOT);
        if (hospitalRepository.existsByHospitalCodeAndHospitalIdNot(hospitalCode, hospitalId)) {
            throw new BusinessException(OrgConstants.DUPLICATE_HOSPITAL_CODE_MESSAGE);
        }

        hospital.setHospitalCode(hospitalCode);
        copyRequestFields(request, hospital);
        hospital.setUpdatedAt(LocalDateTime.now(clock));
        hospitalRepository.save(hospital);

        auditLogService.recordOwnAction(AuditAction.HOSPITAL_UPDATED, OrgConstants.ENTITY_HOSPITAL,
                hospitalId, "Updated hospital " + hospital.getHospitalName() + " (" + hospitalCode + ")");
        return HospitalMapper.toHospitalResponse(hospital);
    }

    @Transactional
    public HospitalResponse updateHospitalStatus(String hospitalId, ActiveStatus newStatus) {
        Hospital hospital = findHospital(hospitalId);
        hospital.setStatus(newStatus);
        hospital.setUpdatedAt(LocalDateTime.now(clock));
        hospitalRepository.save(hospital);

        auditLogService.recordOwnAction(AuditAction.HOSPITAL_STATUS_CHANGED, OrgConstants.ENTITY_HOSPITAL,
                hospitalId, "Changed status of " + hospital.getHospitalName() + " to " + newStatus.name());
        return HospitalMapper.toHospitalResponse(hospital);
    }

    private Hospital findHospital(String hospitalId) {
        return hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital", hospitalId));
    }

    /** Copies the simple fields that are the same for create and edit. */
    private void copyRequestFields(HospitalRequest request, Hospital hospital) {
        hospital.setHospitalName(request.getHospitalName().trim());
        hospital.setAddress(request.getAddress().trim());
        hospital.setCity(request.getCity().trim());
        hospital.setState(request.getState().trim());
        // Phase 8: phone = 10 digits (checked on the DTO), email always in lower case.
        hospital.setContactPhone(InputNormalizer.normalizePhone(request.getContactPhone()));
        hospital.setEmail(InputNormalizer.normalizeEmail(request.getEmail()));

        if (request.getDistanceFromCentralKm() == null) {
            hospital.setDistanceFromCentralKm(defaultDistanceKm);
        } else {
            hospital.setDistanceFromCentralKm(request.getDistanceFromCentralKm());
        }
    }
}
