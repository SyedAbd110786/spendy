package com.spendy.common.api;

import java.util.Map;

/** Standard response envelopes (Blueprint Table 3). */
public final class ApiResponse {
    private ApiResponse() {}

    public static <T> Map<String, Object> data(T data) {
        return new java.util.HashMap<>(Map.of("data", data));
    }

    public static <T> Map<String, Object> data(T data, Map<String, Object> meta) {
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("data", data);
        m.put("meta", meta);
        return m;
    }
}
