package com.sunny.qxshop.common.security;

import com.sunny.qxshop.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 仅用于验证 SecurityConfig 的测试接口，不会被打包到正式应用中。
 */
@RestController
public class SecurityTestController {

    @GetMapping("/api/v1/public/ping")
    public ApiResponse<Map<String, String>> publicPing() {
        return ApiResponse.success(Map.of("status", "UP"));
    }

    @GetMapping("/api/v1/users/me")
    public ApiResponse<Map<String, String>> currentUser() {
        return ApiResponse.success(Map.of("username", "test-user"));
    }

    @GetMapping("/api/v1/admin/test")
    public ApiResponse<Map<String, String>> adminTest() {
        return ApiResponse.success(Map.of("role", "ADMIN"));
    }
}
