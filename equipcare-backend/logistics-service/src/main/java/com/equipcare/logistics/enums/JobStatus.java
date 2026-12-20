package com.equipcare.logistics.enums;

/** Life of a logistics job: waiting for a driver, on the road, done (or cancelled). */
public enum JobStatus {
    PENDING_ASSIGNMENT,
    ASSIGNED,
    COMPLETED,
    CANCELLED
}
