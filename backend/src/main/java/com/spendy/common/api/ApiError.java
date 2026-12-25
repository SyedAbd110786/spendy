package com.spendy.common.api;

import java.util.Map;

/** Typed ApiError: { status, code, message, fieldErrors }. */
public class ApiError extends RuntimeException {
    public final int status;
    public final ErrorCode code;
    public final Map<String, String> fieldErrors;
    public final Object data;

    public ApiError(int status, ErrorCode code, String message) {
        this(status, code, message, Map.of(), null);
    }

    public ApiError(int status, ErrorCode code, String message, Map<String, String> fieldErrors) {
        this(status, code, message, fieldErrors, null);
    }

    public ApiError(int status, ErrorCode code, String message, Map<String, String> fieldErrors, Object data) {
        super(message);
        this.status = status;
        this.code = code;
        this.fieldErrors = fieldErrors;
        this.data = data;
    }
}
