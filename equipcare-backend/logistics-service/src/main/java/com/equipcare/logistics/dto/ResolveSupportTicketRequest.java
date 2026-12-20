package com.equipcare.logistics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/logistics/support-tickets/{ticketId}/resolve. */
@Getter
@Setter
@NoArgsConstructor
public class ResolveSupportTicketRequest {

    @NotBlank(message = "Please write how the problem was solved")
    @Size(max = 1000, message = "The resolution notes can be at most 1000 characters")
    private String resolutionNotes;
}
