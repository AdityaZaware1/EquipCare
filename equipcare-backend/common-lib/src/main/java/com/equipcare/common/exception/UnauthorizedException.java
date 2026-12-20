package com.equipcare.common.exception;

/**
 * Throw this when the user is NOT logged in, or the login details are wrong.
 * The GlobalExceptionHandler turns it into an HTTP 401 response.
 *
 * Example:
 *   throw new UnauthorizedException("Invalid email/user ID or password");
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
