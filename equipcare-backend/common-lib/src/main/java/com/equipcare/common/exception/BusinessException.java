package com.equipcare.common.exception;

/**
 * Throw this when a business rule is broken.
 * The GlobalExceptionHandler turns it into an HTTP 400 response.
 *
 * Examples:
 *   throw new BusinessException("Equipment is not available for allocation");
 *   throw new BusinessException("Email is already registered");
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
