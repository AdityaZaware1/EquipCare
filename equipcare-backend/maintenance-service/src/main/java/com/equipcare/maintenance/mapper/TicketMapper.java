package com.equipcare.maintenance.mapper;

import com.equipcare.maintenance.dto.TicketResponse;
import com.equipcare.maintenance.entity.MaintenanceTicket;

/** Converts a maintenance ticket into the JSON object sent to React. */
public final class TicketMapper {

    private TicketMapper() {
    }

    public static TicketResponse toResponse(MaintenanceTicket ticket) {
        return TicketResponse.builder()
                .ticketId(ticket.getTicketId())
                .assetId(ticket.getAssetId())
                .hospitalId(ticket.getHospitalId())
                .equipmentName(ticket.getEquipmentName())
                .serialNumber(ticket.getSerialNumber())
                .source(ticket.getSource())
                .rentalId(ticket.getRentalId())
                .raisedByUserId(ticket.getRaisedByUserId())
                .raisedByRole(ticket.getRaisedByRole())
                .contactPhone(ticket.getContactPhone())
                .issue(ticket.getIssue())
                .description(ticket.getDescription())
                .expectedDate(ticket.getExpectedDate())
                .status(ticket.getStatus())
                .assignedTechnicianId(ticket.getAssignedTechnicianId())
                .certificateNo(ticket.getCertificateNo())
                .certifiedCondition(ticket.getCertifiedCondition())
                .completedAt(ticket.getCompletedAt())
                .rating(ticket.getRating())
                .feedback(ticket.getFeedback())
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .build();
    }
}
