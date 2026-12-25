package com.spendy.common.api;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Translates every failure into the standard error envelope; no stack traces. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static ResponseEntity<Map<String, Object>> body(int status, ErrorCode code, String message,
                                                            Map<String, String> fieldErrors, Object data) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("status", status);
        b.put("code", code.name());
        b.put("message", message);
        if (fieldErrors != null && !fieldErrors.isEmpty()) b.put("fieldErrors", fieldErrors);
        if (data != null) b.put("data", data);
        return ResponseEntity.status(status).body(b);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(fe -> fields.put(fe.getField(), fe.getDefaultMessage()));
        return body(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields", fields, null);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> badRequest(Exception ex) {
        return body(400, ErrorCode.VALIDATION_FAILED, "Malformed request body or parameter", Map.of(), null);
    }

    @ExceptionHandler(ApiError.class)
    public ResponseEntity<Map<String, Object>> apiError(ApiError ex) {
        return body(ex.status, ex.code, ex.getMessage(), ex.fieldErrors, ex.data);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(ResourceNotFoundException ex) {
        return body(404, ErrorCode.NOT_FOUND, ex.getMessage(), Map.of(), null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> denied(AccessDeniedException ex) {
        return body(404, ErrorCode.NOT_FOUND, "Not found", Map.of(), null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> unauthenticated(AuthenticationException ex) {
        return body(401, ErrorCode.UNAUTHENTICATED, "Please sign in to continue", Map.of(), null);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> domain(IllegalStateException ex) {
        return body(422, ErrorCode.DOMAIN_RULE, ex.getMessage(), Map.of(), null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> illegalArgument(IllegalArgumentException ex) {
        return body(422, ErrorCode.DOMAIN_RULE, ex.getMessage(), Map.of(), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unexpected(Exception ex) {
        ex.printStackTrace(); // server log only; never leaked to clients
        return body(500, ErrorCode.INTERNAL, "Something went wrong — please try again", Map.of(), null);
    }
}
