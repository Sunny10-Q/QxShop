package com.sunny.qxshop.common.exception;

import lombok.Data;
import lombok.Getter;

/**
 * 错误码
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Getter
public enum ErrorCode {

    VALIDATION_ERROR(400,"请求参数错误"),
    UNAUTHORIZED(401,"尚未登录或令牌无效"),
    FORBIDDEN(403,"没有操作权限"),
    RESOURCE_NOT_FOUND(404,"资源不存在"),
    CONFLICT(409,"数据状态冲突"),
    TOO_MANY_REQUESTS(429,"请求过于频繁"),
    INTERNAL_ERROR(500,"系统异常");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

}
