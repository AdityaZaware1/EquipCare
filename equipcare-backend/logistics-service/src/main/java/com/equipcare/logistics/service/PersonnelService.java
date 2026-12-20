package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.PersonnelRequest;
import com.equipcare.logistics.dto.PersonnelResponse;
import com.equipcare.logistics.entity.DeliveryPersonnel;
import com.equipcare.logistics.enums.AuditAction;
import com.equipcare.logistics.enums.PersonnelStatus;
import com.equipcare.logistics.mapper.PersonnelMapper;
import com.equipcare.logistics.repository.DeliveryPersonnelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Delivery drivers: list, add, edit.
 * BUSY is never set by hand: it is set when a job is assigned and cleared when the OTP is verified.
 */
@Service
public class PersonnelService {

    private final DeliveryPersonnelRepository personnelRepository;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public PersonnelService(DeliveryPersonnelRepository personnelRepository,
                            AuditLogSender auditLogSender,
                            Clock clock) {
        this.personnelRepository = personnelRepository;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PersonnelResponse> listPersonnel() {
        List<PersonnelResponse> responses = new ArrayList<>();
        for (DeliveryPersonnel person : personnelRepository.findAllByOrderByPersonnelIdAsc()) {
            responses.add(PersonnelMapper.toResponse(person));
        }
        return responses;
    }

    @Transactional
    public PersonnelResponse createPersonnel(PersonnelRequest request) {
        PersonnelStatus status = chooseManualStatus(request.getStatus());
        LocalDateTime now = LocalDateTime.now(clock);

        DeliveryPersonnel person = new DeliveryPersonnel();
        person.setPersonnelId(String.format(LogisticsConstants.PERSONNEL_ID_FORMAT,
                personnelRepository.getNextPersonnelNumber()));
        copyFields(request, person);
        person.setStatus(status);
        person.setCreatedAt(now);
        person.setUpdatedAt(now);
        personnelRepository.save(person);

        auditLogSender.sendAudit(AuditAction.PERSONNEL_CREATED, LogisticsConstants.AUDIT_ENTITY_PERSONNEL,
                person.getPersonnelId(), "Added driver " + person.getFullName() + " (" + person.getVehicleNumber() + ")");
        return PersonnelMapper.toResponse(person);
    }

    /** Name, phone and vehicle can always change; the status only while the driver is not on a job. */
    @Transactional
    public PersonnelResponse updatePersonnel(String personnelId, PersonnelRequest request) {
        DeliveryPersonnel person = personnelRepository.findByIdForUpdate(personnelId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", personnelId));
        copyFields(request, person);
        if (request.getStatus() != null && request.getStatus() != person.getStatus()) {
            if (person.getCurrentJobId() != null) {
                throw new BusinessException(String.format(LogisticsConstants.DRIVER_ON_JOB_MESSAGE,
                        person.getFullName(), person.getCurrentJobId()));
            }
            person.setStatus(chooseManualStatus(request.getStatus()));
        }
        person.setUpdatedAt(LocalDateTime.now(clock));
        personnelRepository.save(person);

        auditLogSender.sendAudit(AuditAction.PERSONNEL_UPDATED, LogisticsConstants.AUDIT_ENTITY_PERSONNEL,
                personnelId, "Updated driver " + person.getFullName() + " (now " + person.getStatus() + ")");
        return PersonnelMapper.toResponse(person);
    }

    /** Empty -> AVAILABLE. BUSY is refused (the system sets it). */
    private PersonnelStatus chooseManualStatus(PersonnelStatus requestedStatus) {
        if (requestedStatus == null) {
            return PersonnelStatus.AVAILABLE;
        }
        if (requestedStatus == PersonnelStatus.BUSY) {
            throw new BusinessException(LogisticsConstants.BUSY_IS_AUTOMATIC_MESSAGE);
        }
        return requestedStatus;
    }

    private void copyFields(PersonnelRequest request, DeliveryPersonnel person) {
        person.setFullName(request.getFullName().trim());
        person.setPhone(request.getPhone().trim());
        person.setVehicleNumber(request.getVehicleNumber().trim());
        String vehicleType = request.getVehicleType();
        if (vehicleType == null || vehicleType.isBlank()) {
            person.setVehicleType(null);
        } else {
            person.setVehicleType(vehicleType.trim());
        }
    }
}
