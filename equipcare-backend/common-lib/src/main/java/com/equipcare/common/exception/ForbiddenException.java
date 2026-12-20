package com.equipcare.common.exception;

/**
 * Throw this when the user is known, but is NOT allowed to do the action.
 * The GlobalExceptionHandler turns it into an HTTP 403 response.
 *
 * Example:
 *   throw new ForbiddenException("Your account is inactive. Contact the Group Admin.");
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
