package com.era.ums.shared.exception;

/**
 * Base exception for all UMS domain exceptions.
 * Extend this for specific error types — never throw this directly.
 */
public class UmsException extends RuntimeException {

    public UmsException(String message) {
        super(message);
    }

    public UmsException(String message, Throwable cause) {
        super(message, cause);
    }
}