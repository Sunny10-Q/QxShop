package com.sunny.qxshop.common.security;


import java.time.Instant;

/**
 * Token返回对象
 * @author 晴曛
 * @since 2026-07-27
 *
 * JwtTokenService 签发 Token 后的返回结果。
 * @param value JWT 字符串
 * @param issuedAt 签发时间
 * @param expiresAt 过期时间
 */
public record IssuedToken(String value, Instant issuedAt,Instant expiresAt) {

    /**
     * 返回 Token 的有效秒数，用于登录接口的 expiresInSeconds。
     */
    public long expiresInSeconds() {
        return expiresAt.getEpochSecond() - issuedAt.getEpochSecond();
    }

}
