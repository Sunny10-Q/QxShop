package com.sunny.qxshop.common.security;


import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * 负责签发商城用户、管理员和刷新令牌
 * @author 晴曛
 * @since 2026-07-27
 */
@Service
public class JwtTokenService {

    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";

    private static final String PRINCIPAL_TYPE_USER = "user";
    private static final String PRINCIPAL_TYPE_ADMIN = "admin";

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;
    private final Clock clock;

    public JwtTokenService(JwtEncoder jwtEncoder, JwtProperties properties, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * 签发商城用户 Access Token。
     */
    public IssuedToken issueUserAccessToken(Long userId, String userNo) {
        return issueToken(
                userId.toString(),
                PRINCIPAL_TYPE_USER,
                TOKEN_TYPE_ACCESS,
                properties.getAccessTokenTtl(),
                List.of("ROLE_USER"),
                userNo,
                null
        );
    }

    /**
     * 签发管理后台 Access Token。
     */
    public IssuedToken issueAdminAccessToken(Long adminId, String adminNo, Collection<String> authorities) {
        return issueToken(
                adminId.toString(),
                PRINCIPAL_TYPE_ADMIN,
                TOKEN_TYPE_ACCESS,
                properties.getAdminAccessTokenTtl(),
                authorities,
                adminNo,
                null
        );
    }

    /**
     * 签发 Refresh Token。
     *
     * sessionId 对应 user_sessions 中的一条登录会话。
     */
    public IssuedToken issueRefreshToken(
            Long userId,
            String userNo,
            Long sessionId
    ) {
        return issueToken(
                userId.toString(),
                PRINCIPAL_TYPE_USER,
                TOKEN_TYPE_REFRESH,
                properties.getRefreshTokenTtl(),
                List.of(),
                userNo,
                sessionId.toString()
        );
    }

    private IssuedToken issueToken(
            String subject,
            String principalType,
            String tokenType,
            Duration ttl,
            Collection<String> authorities,
            String principalNo,
            String sessionId
    ) {
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(ttl);

        JwtClaimsSet.Builder claimsBuilder =
                JwtClaimsSet.builder()
                        .issuer(properties.getIssuer())
                        .subject(subject)
                        .audience(List.of(properties.getAudience()))
                        .issuedAt(issuedAt)
                        .notBefore(issuedAt)
                        .expiresAt(expiresAt)
                        .id(UUID.randomUUID().toString())
                        .claim("token_type", tokenType)
                        .claim("principal_type", principalType)
                        .claim("principal_no", principalNo)
                        .claim(
                                "authorities",
                                List.copyOf(authorities)
                        );

        // 只有 Refresh Token 才携带 session_id。
        if (sessionId != null) {
            claimsBuilder.claim("session_id", sessionId);
        }

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .type("JWT")
                .build();

        String tokenValue = jwtEncoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claimsBuilder.build()
                )
        ).getTokenValue();

        return new IssuedToken(
                tokenValue,
                issuedAt,
                expiresAt
        );
    }
}