package com.era.ums.shared.exception;

public class InvalidCredentialsException extends UmsException {

    public InvalidCredentialsException(String message) {
        super(message);
    }

    public InvalidCredentialsException(String message, Throwable cause) {
        super(message, cause);
    }
}
