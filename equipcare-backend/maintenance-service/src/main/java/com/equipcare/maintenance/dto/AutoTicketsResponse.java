package com.equipcare.maintenance.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Answer of POST /api/maintenance/internal/auto-tickets. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AutoTicketsResponse {

    private List<String> createdTicketIds;
    private List<SkippedAutoTicket> skipped;
}
