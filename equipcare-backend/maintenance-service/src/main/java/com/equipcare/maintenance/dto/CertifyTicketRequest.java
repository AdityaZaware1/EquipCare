package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.CertifiedCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/maintenance/tickets/{ticketId}/certify. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CertifyTicketRequest {

    @NotNull
    private CertifiedCondition certifiedCondition;

    @Size(max = 1000)
    private String notes;
}
