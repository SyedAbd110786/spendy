package com.spendy.common.api;

/** Stable machine-readable error codes. */
public enum ErrorCode {
    VALIDATION_FAILED,
    INVALID_CREDENTIALS,
    TOKEN_EXPIRED,
    UNAUTHENTICATED,
    NOT_FOUND,
    DOMAIN_RULE,
    SYNC_CONFLICT,
    RATE_LIMITED,
    NOT_IMPLEMENTED,
    INTERNAL
}
