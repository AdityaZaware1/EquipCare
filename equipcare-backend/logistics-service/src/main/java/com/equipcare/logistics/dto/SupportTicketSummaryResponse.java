package com.equipcare.logistics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The summary cards of the Support Tickets page. urgentOpen = URGENT tickets that are not resolved yet. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportTicketSummaryResponse {

    private long open;
    private long inProgress;
    private long resolved;
    private long urgentOpen;
}
