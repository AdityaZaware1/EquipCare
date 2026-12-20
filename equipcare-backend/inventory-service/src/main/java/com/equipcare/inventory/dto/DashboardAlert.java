package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AlertSeverity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One alert line on the dashboard. linkPath is the React route to open when it is clicked. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardAlert {

    private AlertSeverity severity;
    private String title;
    private String detail;
    private String linkPath;
}
