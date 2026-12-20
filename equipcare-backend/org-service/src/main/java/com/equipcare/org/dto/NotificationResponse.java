package com.equipcare.org.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One notification in the bell. "read" is for the CURRENT user only. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {

    private String notificationId;
    private String severity;
    private String title;
    private String message;
    private String linkPath;
    private String referenceId;
    private LocalDateTime createdAt;
    private boolean read;
}
