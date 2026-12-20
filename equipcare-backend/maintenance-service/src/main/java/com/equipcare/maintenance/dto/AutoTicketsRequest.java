package com.equipcare.maintenance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Body of POST /api/maintenance/internal/auto-tickets: all assets of one job run in ONE call. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AutoTicketsRequest {

    @NotNull(message = "items is required")
    @Valid
    private List<AutoTicketItem> items;
}
