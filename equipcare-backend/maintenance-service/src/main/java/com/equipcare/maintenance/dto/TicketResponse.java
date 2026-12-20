package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.CertifiedCondition;
import com.equipcare.maintenance.enums.TicketSource;
import com.equipcare.maintenance.enums.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One maintenance ticket as JSON. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketResponse {

    private String ticketId;
    private String assetId;
    private String hospitalId;
    private String equipmentName;
    private String serialNumber;
    private TicketSource source;
    private String rentalId;
    private String raisedByUserId;
    private String raisedByRole;
    private String contactPhone;
    private String issue;
    private String description;
    private LocalDate expectedDate;
    private TicketStatus status;
    private String assignedTechnicianId;
    private String certificateNo;
    private CertifiedCondition certifiedCondition;
    private LocalDateTime completedAt;
    private Integer rating;
    private String feedback;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
