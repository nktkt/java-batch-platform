package com.example.batch.common.exception;

public class FatalSystemException extends BatchPlatformException {

    public FatalSystemException(String message) {
        super(message);
    }

    public FatalSystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
