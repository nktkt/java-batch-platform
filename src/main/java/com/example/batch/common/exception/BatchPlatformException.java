package com.example.batch.common.exception;

public class BatchPlatformException extends RuntimeException {

    public BatchPlatformException(String message) {
        super(message);
    }

    public BatchPlatformException(String message, Throwable cause) {
        super(message, cause);
    }
}
