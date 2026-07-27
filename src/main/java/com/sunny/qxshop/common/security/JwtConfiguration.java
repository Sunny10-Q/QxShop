package com.sunny.qxshop.common.security;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.util.Base64;
import java.util.List;

/**
 * JWT 签名、验签及公共声明校验配置。
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Configuration
public class JwtConfiguration {


    /**
     * 统一提供当前时间，测试时可以替换成固定时间。
     */
    @Bean
    public Clock jwtClock() {
        return Clock.systemUTC();
    }

    /**
     * 将配置中的 Base64 字符串转换成 HMAC-SHA256 密钥。
     */
    @Bean
    public SecretKey jwtSecretKey(JwtProperties properties) {
        byte[] keyBytes;

        try {
            keyBytes = Base64.getDecoder().decode(properties.getSecret());

        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "qxshop.security.jwt.secret 必须是合法的 Base64 字符串",
                    exception
            );
        }

        // HS256 至少需要 256 bit，即 32 字节密钥。
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "qxshop.security.jwt.secret 解码后不能少于 32 字节"
            );
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    /**
     * JwtEncoder 负责签发 Token。
     */
    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        //创建jwt令牌
        return NimbusJwtEncoder
                .withSecretKey(jwtSecretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    /**
     * JwtDecoder 负责验证 Token 签名、过期时间、签发者和受众。
     */
    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey jwtSecretKey,
            JwtProperties properties
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // 默认校验 exp、nbf、iss 等标准声明。
        OAuth2TokenValidator<Jwt> defaultValidator =
                JwtValidators.createDefaultWithIssuer(
                        properties.getIssuer()
                );

        // aud 可能包含多个受众，因此类型是 List<String>。
        OAuth2TokenValidator<Jwt> audienceValidator =
                new JwtClaimValidator<List<String>>(
                        "aud",
                        audience -> audience != null
                                && audience.contains(
                                properties.getAudience()
                        )
                );

        // Token 必须同时通过默认校验和 audience 校验。
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        defaultValidator,
                        audienceValidator
                )
        );

        return decoder;
    }
}