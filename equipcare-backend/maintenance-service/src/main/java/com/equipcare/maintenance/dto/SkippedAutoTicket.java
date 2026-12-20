package com.equipcare.maintenance.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** An asset for which no automatic ticket was made, and why (usually: it already has an open ticket). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SkippedAutoTicket {

    private String assetId;
    private String reason;
}
