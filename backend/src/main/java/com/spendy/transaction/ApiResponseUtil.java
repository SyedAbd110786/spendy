package com.spendy.transaction;

import com.spendy.common.api.ApiResponse;

import java.util.Map;

/** Small helper so services can build the standard envelope. */
final class ApiResponseUtil {
    private ApiResponseUtil() {}

    static <T> Map<String, Object> data(T data, Map<String, Object> meta) {
        return ApiResponse.data(data, meta);
    }
}
