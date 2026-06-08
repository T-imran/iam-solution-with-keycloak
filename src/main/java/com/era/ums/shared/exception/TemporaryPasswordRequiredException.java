package com.era.ums.shared.exception;

public class TemporaryPasswordRequiredException extends UmsException {

    public TemporaryPasswordRequiredException(String message) {
        super(message);
    }

    public TemporaryPasswordRequiredException(String message, Throwable cause) {
        super(message, cause);
    }
}
