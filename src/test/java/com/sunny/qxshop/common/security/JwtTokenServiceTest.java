package com.sunny.qxshop.common.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 JwtTokenService 为不同登录主体签发的 Token 内容和有效期。
 */
class JwtTokenServiceTest {

    private static final Instant FIXED_TIME =
            Instant.now().truncatedTo(ChronoUnit.SECONDS);

    private JwtTokenService tokenService;
    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        JwtProperties properties = createProperties();
        JwtConfiguration configuration = new JwtConfiguration();
        SecretKey secretKey = configuration.jwtSecretKey(properties);
        JwtEncoder encoder = configuration.jwtEncoder(secretKey);
        decoder = configuration.jwtDecoder(secretKey, properties);

        Clock fixedClock = Clock.fixed(FIXED_TIME, ZoneOffset.UTC);
        tokenService = new JwtTokenService(
                encoder,
                properties,
                fixedClock
        );
    }

    @Test
    void shouldIssueUserAccessToken() {
        IssuedToken issuedToken =
                tokenService.issueUserAccessToken(
                        10001L,
                        "USR-10001"
                );

        Jwt jwt = decoder.decode(issuedToken.value());

        assertThat(jwt.getSubject()).isEqualTo("10001");
        assertThat(jwt.getClaimAsString("token_type"))
                .isEqualTo("access");
        assertThat(jwt.getClaimAsString("principal_type"))
                .isEqualTo("user");
        assertThat(jwt.getClaimAsString("principal_no"))
                .isEqualTo("USR-10001");
        assertThat(jwt.getClaimAsStringList("authorities"))
                .containsExactly("ROLE_USER");
        assertThat(jwt.getClaimAsString("session_id")).isNull();
        assertThat(issuedToken.issuedAt()).isEqualTo(FIXED_TIME);
        assertThat(issuedToken.expiresAt())
                .isEqualTo(FIXED_TIME.plus(Duration.ofMinutes(15)));
        assertThat(issuedToken.expiresInSeconds()).isEqualTo(900);
    }

    @Test
    void shouldIssueAdminAccessTokenWithPermissions() {
        IssuedToken issuedToken =
                tokenService.issueAdminAccessToken(
                        90001L,
                        "ADM-10001",
                        List.of(
                                "ROLE_ADMIN",
                                "product:read",
                                "product:update"
                        )
                );

        Jwt jwt = decoder.decode(issuedToken.value());

        assertThat(jwt.getSubject()).isEqualTo("90001");
        assertThat(jwt.getClaimAsString("token_type"))
                .isEqualTo("access");
        assertThat(jwt.getClaimAsString("principal_type"))
                .isEqualTo("admin");
        assertThat(jwt.getClaimAsString("principal_no"))
                .isEqualTo("ADM-10001");
        assertThat(jwt.getClaimAsStringList("authorities"))
                .containsExactly(
                        "ROLE_ADMIN",
                        "product:read",
                        "product:update"
                );
        assertThat(issuedToken.expiresInSeconds()).isEqualTo(600);
    }

    @Test
    void shouldIssueRefreshTokenBoundToSession() {
        IssuedToken issuedToken =
                tokenService.issueRefreshToken(
                        10001L,
                        "USR-10001",
                        50001L
                );

        Jwt jwt = decoder.decode(issuedToken.value());

        assertThat(jwt.getSubject()).isEqualTo("10001");
        assertThat(jwt.getClaimAsString("token_type"))
                .isEqualTo("refresh");
        assertThat(jwt.getClaimAsString("principal_type"))
                .isEqualTo("user");
        assertThat(jwt.getClaimAsString("session_id"))
                .isEqualTo("50001");
        assertThat(jwt.getClaimAsStringList("authorities")).isEmpty();
        assertThat(issuedToken.expiresInSeconds())
                .isEqualTo(Duration.ofDays(30).toSeconds());
    }

    @Test
    void shouldKeepUserAndAdminIdentityTypesSeparated() {
        IssuedToken userToken =
                tokenService.issueUserAccessToken(
                        10001L,
                        "USR-10001"
                );
        IssuedToken adminToken =
                tokenService.issueAdminAccessToken(
                        10001L,
                        "ADM-10001",
                        List.of("ROLE_ADMIN")
                );

        Jwt userJwt = decoder.decode(userToken.value());
        Jwt adminJwt = decoder.decode(adminToken.value());

        // 即使两类主体的数据库 ID 相同，也能依靠 principal_type 准确区分。
        assertThat(userJwt.getSubject()).isEqualTo(adminJwt.getSubject());
        assertThat(userJwt.getClaimAsString("principal_type"))
                .isEqualTo("user");
        assertThat(adminJwt.getClaimAsString("principal_type"))
                .isEqualTo("admin");
        assertThat(userJwt.getId()).isNotEqualTo(adminJwt.getId());
    }

    private JwtProperties createProperties() {
        JwtProperties properties = new JwtProperties();
        properties.setIssuer("qxshop");
        properties.setAudience("qxshop-web");
        properties.setAccessTokenTtl(Duration.ofMinutes(15));
        properties.setRefreshTokenTtl(Duration.ofDays(30));
        properties.setAdminAccessTokenTtl(Duration.ofMinutes(10));
        properties.setSecret(Base64.getEncoder().encodeToString(
                "0123456789abcdef0123456789abcdef"
                        .getBytes(StandardCharsets.UTF_8)
        ));
        return properties;
    }
}
