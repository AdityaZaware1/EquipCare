package com.equipcare.common.scheduler;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** What one job run did: how many items it looked at, how many it changed, and a short text for the admin. */
@Getter
@AllArgsConstructor
public class JobResult {

    private final int itemsChecked;
    private final int itemsChanged;
    private final String summary;
}
