package com.sunny.qxshop.common.security;


import com.sunny.qxshop.common.api.ApiResponse;
import com.sunny.qxshop.common.exception.ErrorCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 登录后因权限不够返回的JSON
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {


    private final ObjectMapper objectMapper;

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
        // 在这里返回 403 JSON
        //定义返回格式
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        //返回正文
        ApiResponse<Void> body = ApiResponse.failure(
                ErrorCode.FORBIDDEN.getCode(),
                ErrorCode.FORBIDDEN.getMessage()
        );
        //写入流
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
