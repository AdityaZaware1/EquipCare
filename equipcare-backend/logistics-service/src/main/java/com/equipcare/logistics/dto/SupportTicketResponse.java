package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.SupportCategory;
import com.equipcare.logistics.enums.SupportPriority;
import com.equipcare.logistics.enums.SupportSource;
import com.equipcare.logistics.enums.SupportStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * A support ticket as React sees it: all columns, the labels, and what the CALLER may do with it.
 * It never contains OTP values or hashes (not even for OTP_ISSUE tickets).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportTicketResponse {

    private String ticketId;
    private String deliveryId;
    private String jobId;
    private String rentalId;
    private String equipmentName;
    private String hospitalId;
    private String renterId;
    private SupportCategory category;
    private String categoryLabel;
    private SupportPriority priority;
    private String priorityLabel;
    private SupportStatus status;
    private String statusLabel;
    private SupportSource source;
    private String sourceLabel;
    private String subject;
    private String description;
    private String raisedByUserId;
    private String raisedByName;
    private String assignedToUserId;
    private String assignedToName;
    private String resolutionNotes;
    private String resolvedBy;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private boolean canStart;
    private boolean canResolve;
}
