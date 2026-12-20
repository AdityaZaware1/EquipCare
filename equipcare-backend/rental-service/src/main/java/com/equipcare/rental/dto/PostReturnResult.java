package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Answer of maintenance-service's post-return endpoint: the ticket and the sanitization request it opened. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostReturnResult {

    private String ticketId;
    private String sanitizationRequestId;
}
