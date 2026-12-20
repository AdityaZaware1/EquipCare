package com.equipcare.maintenance.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.CertifyTicketRequest;
import com.equipcare.maintenance.dto.ReadinessUpdateRequest;
import com.equipcare.maintenance.dto.TicketResponse;
import com.equipcare.maintenance.entity.MaintenanceRecord;
import com.equipcare.maintenance.entity.MaintenanceTicket;
import com.equipcare.maintenance.enums.AlertSeverity;
import com.equipcare.maintenance.enums.AuditAction;
import com.equipcare.maintenance.enums.CertifiedCondition;
import com.equipcare.maintenance.enums.MaintenanceOutcome;
import com.equipcare.maintenance.enums.MaintenanceType;
import com.equipcare.maintenance.enums.ReadinessCheckType;
import com.equipcare.maintenance.enums.TicketStatus;
import com.equipcare.maintenance.mapper.TicketMapper;
import com.equipcare.maintenance.repository.MaintenanceRecordRepository;
import com.equipcare.maintenance.repository.MaintenanceTicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * POST /tickets/{ticketId}/certify: the maintenance user certifies the repair (port of
 * performMaintenanceCertification in shared/rental-ui.js, but for assets).
 *
 * In ONE transaction: certificate number MCERT-xxxxxx from a sequence, a CORRECTIVE maintenance record
 * with outcome CLEARED, the ticket COMPLETED, and inventory-service told "maintenance CLEARED".
 */
@Service
public class TicketCertificationService {

    private final MaintenanceTicketService ticketService;
    private final MaintenanceTicketRepository ticketRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final InventoryGateway inventoryGateway;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public TicketCertificationService(MaintenanceTicketService ticketService,
                                      MaintenanceTicketRepository ticketRepository,
                                      MaintenanceRecordRepository maintenanceRecordRepository,
                                      InventoryGateway inventoryGateway,
                                      AuditLogSender auditLogSender,
                                      NotificationSender notificationSender,
                                      Clock clock) {
        this.ticketService = ticketService;
        this.ticketRepository = ticketRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.inventoryGateway = inventoryGateway;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    @Transactional
    public TicketResponse certify(String ticketId, CertifyTicketRequest request) {
        MaintenanceTicket ticket = ticketService.findTicket(ticketId);
        checkCanCertify(ticket, request.getCertifiedCondition());
        String technicianId = CurrentUserHelper.getCurrentUser().getUserId();
        LocalDateTime now = LocalDateTime.now(clock);

        MaintenanceRecord record = buildCorrectiveRecord(ticket, request.getNotes(), technicianId, now);
        maintenanceRecordRepository.saveAndFlush(record);
        completeTicket(ticket, request.getCertifiedCondition(), technicianId, now);
        ticketRepository.saveAndFlush(ticket);

        // The asset may be used again: maintenance CLEARED, condition = the certified condition.
        inventoryGateway.updateReadiness(ticket.getAssetId(), ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.MAINTENANCE)
                .maintenanceStatus(MaintenanceConstants.MAINTENANCE_STATUS_CLEARED)
                .condition(request.getCertifiedCondition().name())
                .referenceId(ticket.getCertificateNo())
                .notes("Ticket " + ticketId + " certified (" + ticket.getCertificateNo() + ")")
                .build());

        reportCertification(ticket);
        return TicketMapper.toResponse(ticket);
    }

    /**
     * Only an unfinished ticket can be certified, and only when the device really works again:
     * "NEEDS_REPAIR" is not a certifiable result (record a maintenance job IN_PROGRESS instead).
     */
    private void checkCanCertify(MaintenanceTicket ticket, CertifiedCondition condition) {
        if (ticket.getStatus() == TicketStatus.COMPLETED) {
            throw new BusinessException("Ticket " + ticket.getTicketId() + " is already completed");
        }
        if (condition == CertifiedCondition.NEEDS_REPAIR) {
            throw new BusinessException("Equipment that still needs repair cannot be certified");
        }
    }

    private MaintenanceRecord buildCorrectiveRecord(MaintenanceTicket ticket, String notes,
                                                    String technicianId, LocalDateTime now) {
        MaintenanceRecord record = new MaintenanceRecord();
        record.setMaintenanceId(String.format(MaintenanceConstants.MAINTENANCE_ID_FORMAT,
                maintenanceRecordRepository.getNextMaintenanceNumber()));
        record.setAssetId(ticket.getAssetId());
        record.setHospitalId(ticket.getHospitalId());
        record.setEquipmentName(ticket.getEquipmentName());
        record.setSerialNumber(ticket.getSerialNumber());
        record.setMaintenanceType(MaintenanceType.CORRECTIVE);
        record.setOutcomeStatus(MaintenanceOutcome.CLEARED);
        record.setCost(BigDecimal.ZERO);
        record.setNotes(notesOrDefault(notes, "Repair certified for ticket " + ticket.getTicketId()));
        record.setTechnicianId(technicianId);
        record.setTicketId(ticket.getTicketId());
        record.setPerformedAt(now);
        return record;
    }

    private void completeTicket(MaintenanceTicket ticket, CertifiedCondition condition,
                                String technicianId, LocalDateTime now) {
        ticket.setCertificateNo(String.format(MaintenanceConstants.MAINTENANCE_CERTIFICATE_FORMAT,
                ticketRepository.getNextCertificateNumber()));
        ticket.setCertifiedCondition(condition);
        ticket.setStatus(TicketStatus.COMPLETED);
        if (ticket.getAssignedTechnicianId() == null) {
            ticket.setAssignedTechnicianId(technicianId);
        }
        ticket.setCompletedAt(now);
        ticket.setUpdatedAt(now);
    }

    /** Audit log, and tell the hospital that raised it (or the Inventory Manager for a central asset). */
    private void reportCertification(MaintenanceTicket ticket) {
        String ticketId = ticket.getTicketId();
        String title = "Maintenance certified (" + ticket.getAssetId() + ")";
        String message = ticket.getEquipmentName() + " (" + ticket.getAssetId() + ") was repaired and certified "
                + ticket.getCertificateNo() + " for ticket " + ticketId + ".";
        auditLogSender.sendAudit(AuditAction.TICKET_CERTIFIED, MaintenanceConstants.AUDIT_ENTITY_TICKET, ticketId,
                "Certified " + ticketId + " (" + ticket.getCertificateNo() + ") for " + ticket.getAssetId());
        if (ticket.getHospitalId() != null) {
            notificationSender.sendToHospitalManager(ticket.getHospitalId(), AlertSeverity.INFO, title, message,
                    MaintenanceConstants.LINK_HOSPITAL_INVENTORY, ticket.getAssetId());
        } else {
            notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER), AlertSeverity.INFO, title,
                    message, MaintenanceConstants.LINK_INVENTORY_READINESS, ticket.getAssetId());
        }
    }

    private String notesOrDefault(String notes, String defaultNotes) {
        if (notes == null || notes.isBlank()) {
            return defaultNotes;
        }
        return notes.trim();
    }
}
