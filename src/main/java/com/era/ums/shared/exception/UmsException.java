package com.era.ums.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Base exception for all UMS domain exceptions.
 * Safeguards legacy string-only throws while enabling structured status tracking.
 */
public abstract class UmsException extends RuntimeException {

    private final HttpStatus status;

    /**
     * Legacy Constructor: Prevents old code from breaking.
     * Automatically assigns an INTERNAL_SERVER_ERROR (500) status.
     */
    public UmsException(String message) {
        super(message);
        this.status = HttpStatus.INTERNAL_SERVER_ERROR;
    }

    /**
     * Legacy Constructor with Cause: Prevents old code with root causes from breaking.
     */
    public UmsException(String message, Throwable cause) {
        super(message, cause);
        this.status = HttpStatus.INTERNAL_SERVER_ERROR;
    }

    /**
     * Target Constructor: For your new status-driven architecture.
     */
    public UmsException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public UmsException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return this.status;
    }
}