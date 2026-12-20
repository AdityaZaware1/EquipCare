package com.equipcare.logistics.mapper;

import com.equipcare.logistics.dto.SupportTicketResponse;
import com.equipcare.logistics.entity.SupportTicket;

/** support_ticket row -> SupportTicketResponse (the "can" flags are decided by the service for the caller). */
public final class SupportTicketMapper {

    private SupportTicketMapper() {
    }

    public static SupportTicketResponse toResponse(SupportTicket ticket, boolean canStart, boolean canResolve) {
        return SupportTicketResponse.builder()
                .ticketId(ticket.getTicketId())
                .deliveryId(ticket.getDeliveryId())
                .jobId(ticket.getJobId())
                .rentalId(ticket.getRentalId())
                .equipmentName(ticket.getEquipmentName())
                .hospitalId(ticket.getHospitalId())
                .renterId(ticket.getRenterId())
                .category(ticket.getCategory())
                .categoryLabel(ticket.getCategory().getLabel())
                .priority(ticket.getPriority())
                .priorityLabel(ticket.getPriority().getLabel())
                .status(ticket.getStatus())
                .statusLabel(ticket.getStatus().getLabel())
                .source(ticket.getSource())
                .sourceLabel(ticket.getSource().getLabel())
                .subject(ticket.getSubject())
                .description(ticket.getDescription())
                .raisedByUserId(ticket.getRaisedByUserId())
                .raisedByName(ticket.getRaisedByName())
                .assignedToUserId(ticket.getAssignedToUserId())
                .assignedToName(ticket.getAssignedToName())
                .resolutionNotes(ticket.getResolutionNotes())
                .resolvedBy(ticket.getResolvedBy())
                .resolvedAt(ticket.getResolvedAt())
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .canStart(canStart)
                .canResolve(canResolve)
                .build();
    }
}
