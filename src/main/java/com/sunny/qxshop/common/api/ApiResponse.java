package com.sunny.qxshop.common.api;

import lombok.Getter;
import org.slf4j.MDC;

/**
 * 统一 API 响应体。
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Getter
public class ApiResponse<T> {

    private int code;

    private String message;

    private T data;

    private String requestId;

    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> tApiResponse = new ApiResponse<>();
        tApiResponse.code = 200;
        tApiResponse.message = "success";
        tApiResponse.data = data;
        tApiResponse.requestId = MDC.get("requestId");
        return tApiResponse;
    }

    public static <T> ApiResponse<T> success() {
        return success(null);
    }

    public static <T> ApiResponse<T> failure(int code ,String message) {
        ApiResponse<T> objectApiResponse = new ApiResponse<>();
        objectApiResponse.code = code;
        objectApiResponse.message = message;
        objectApiResponse.data = null;
        objectApiResponse.requestId = MDC.get("requestId");
        return objectApiResponse;
    }



}
