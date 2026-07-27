package com.sunny.qxshop.common.api;

import com.sunny.qxshop.common.exception.ErrorCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void shouldCreateSuccessResponse() {
        MDC.put("requestId", "test-request-001");

        ApiResponse<Map<String, String>> response =
                ApiResponse.success(Map.of("status", "UP"));

        assertThat(response.getCode()).isEqualTo(200);
        assertThat(response.getMessage()).isEqualTo("success");
        assertThat(response.getData()).containsEntry("status", "UP");
        assertThat(response.getRequestId()).isEqualTo("test-request-001");
    }

    @Test
    void shouldCreateFailureResponse() {
        MDC.put("requestId", "test-request-002");

        ApiResponse<Void> response =
                ApiResponse.failure(ErrorCode.VALIDATION_ERROR.getCode(), "请求参数错误");

        assertThat(response.getCode()).isEqualTo(400);
        assertThat(response.getMessage()).isEqualTo("请求参数错误");
        assertThat(response.getData()).isNull();
        assertThat(response.getRequestId()).isEqualTo("test-request-002");
    }
}