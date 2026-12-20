package com.equipcare.common.exception;

/**
 * Throw this when another microservice we depend on cannot be reached.
 * The GlobalExceptionHandler turns it into an HTTP 503 response.
 *
 * Example:
 *   throw new ServiceUnavailableException("Organization service is not available. Please try again later.");
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
