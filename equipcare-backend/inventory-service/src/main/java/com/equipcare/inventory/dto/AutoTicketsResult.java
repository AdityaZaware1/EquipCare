package com.equipcare.inventory.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Answer of maintenance-service POST /api/maintenance/internal/auto-tickets. */
@Getter
@Setter
@NoArgsConstructor
public class AutoTicketsResult {

    private List<String> createdTicketIds = new ArrayList<>();
    private List<SkippedItem> skipped = new ArrayList<>();

    /** An asset that got no new ticket (it already has an open one). */
    @Getter
    @Setter
    @NoArgsConstructor
    public static class SkippedItem {
        private String assetId;
        private String reason;
    }
}
