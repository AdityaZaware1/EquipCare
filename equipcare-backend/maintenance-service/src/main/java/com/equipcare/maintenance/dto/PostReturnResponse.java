package com.equipcare.maintenance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Answer of POST /api/maintenance/internal/post-return: the ticket and sanitization request of the returned device. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostReturnResponse {

    private String ticketId;
    private String sanitizationRequestId;
}
