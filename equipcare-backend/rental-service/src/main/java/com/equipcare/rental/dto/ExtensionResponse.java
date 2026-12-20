package com.equipcare.rental.dto;

import com.equipcare.rental.enums.ExtensionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** An extension request as React sees it (every column). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExtensionResponse {

    private String extensionId;
    private String rentalId;
    private String renterId;
    private String hospitalId;
    private LocalDate requestedEndDate;
    private LocalDate previousEndDate;
    private int addedDays;
    private BigDecimal addedCost;
    private String reason;
    private ExtensionStatus status;
    private String decisionNotes;
    private String decidedBy;
    private LocalDateTime decidedAt;
    private String requestedBy;
    private LocalDateTime createdAt;
}
