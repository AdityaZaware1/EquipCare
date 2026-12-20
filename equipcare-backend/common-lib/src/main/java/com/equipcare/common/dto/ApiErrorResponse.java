package com.equipcare.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * The SAME error shape is returned by every service when something goes wrong.
 *
 * Example JSON that React receives:
 * {
 *   "timestamp": "2026-12-18T10:15:30",
 *   "status": 404,
 *   "error": "Not Found",
 *   "message": "Hospital not found with id: HOSP-099",
 *   "path": "/api/org/hospitals/HOSP-099",
 *   "fieldErrors": null
 * }
 *
 * Because the shape is always the same, React can always show "message" to the user.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiErrorResponse {

    private LocalDateTime timestamp;

    /** HTTP status number, for example 400 or 404. */
    private int status;

    /** Short HTTP status text, for example "Bad Request". */
    private String error;

    /** Human-readable message that React can show on screen. */
    private String message;

    /** The URL that was called. */
    private String path;

    /** Only filled for form validation errors: field name -> error message. */
    private Map<String, String> fieldErrors;
}
