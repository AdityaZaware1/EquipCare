package com.equipcare.common.exception;

/**
 * Throw this when something the user asked for does not exist.
 * The GlobalExceptionHandler turns it into an HTTP 404 response.
 *
 * Example:
 *   throw new ResourceNotFoundException("Hospital", hospitalId);
 *   -> message: "Hospital not found with id: HOSP-099"
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resourceName, Object id) {
        super(resourceName + " not found with id: " + id);
    }
}
