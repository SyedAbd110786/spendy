package com.spendy.common.api;

/** Cross-user or missing resource: always 404 so existence is not disclosed. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
