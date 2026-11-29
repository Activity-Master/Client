package com.guicedee.activitymaster.fsdm.client.services.exceptions;

public class ResourceItemDataException extends ActivityMasterException {
    public ResourceItemDataException() {}

    public ResourceItemDataException(String message) {
        super(message);
    }

    public ResourceItemDataException(String message, Throwable cause) {
        super(message, cause);
    }

    public ResourceItemDataException(Throwable cause) {
        super(cause);
    }

    public ResourceItemDataException(
            String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
        super(message, cause, enableSuppression, writableStackTrace);
    }
}
