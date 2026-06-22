package com.era.ums.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Clean application exception to be used exclusively moving forward.
 */
public class AppException extends UmsException {

    /**
     * The target constructor you will always use across modules.
     * Example: throw new AppException(HttpStatus.BAD_REQUEST, "Invalid parameter");
     */
    public AppException(HttpStatus status, String message) {
        super(status, message);
    }

    /**
     * Target constructor with a root cause tracking hook.
     */
    public AppException(HttpStatus status, String message, Throwable cause) {
        super(status, message, cause);
    }
}