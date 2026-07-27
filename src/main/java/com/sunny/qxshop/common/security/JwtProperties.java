package com.sunny.qxshop.common.security;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * 将 application.yml 中 qxshop.security.jwt 下的配置
 * 绑定为 Java 对象。
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "qxshop.security.jwt")
public class JwtProperties {

    /**
     * Token 签发者，例如 qxshop。
     */
    @NotBlank
    private String issuer;

    /**
     * Token 的预期使用方，例如 qxshop-web。
     */
    @NotBlank
    private String audience;

    /**
     * 商城用户 Access Token 有效期。
     */
    @NotNull
    private Duration accessTokenTtl;

    /**
     * Refresh Token 有效期。
     */
    @NotNull
    private Duration refreshTokenTtl;

    /**
     * 管理员 Access Token 有效期。
     */
    @NotNull
    private Duration adminAccessTokenTtl;

    /**
     * Base64 编码的 JWT 对称签名密钥。
     *
     * 生产环境必须通过 JWT_SECRET 环境变量提供，
     * 不能把真实密钥写入配置文件或提交到版本库。
     */
    @NotBlank
    private String secret;
}