package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Body of maintenance-service POST /api/maintenance/internal/auto-tickets. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AutoTicketsRequest {

    private List<AutoTicketItem> items;
}
