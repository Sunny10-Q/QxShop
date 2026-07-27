package com.sunny.qxshop.common.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.JwsHeader;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证 JWT 编码器、解码器、签名以及公共声明校验规则。
 */
class JwtConfigurationTest {

    private static final String ISSUER = "qxshop";
    private static final String AUDIENCE = "qxshop-web";

    private JwtConfiguration configuration;
    private JwtProperties properties;
    private JwtEncoder encoder;
    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        configuration = new JwtConfiguration();
        properties = createProperties(
                "0123456789abcdef0123456789abcdef"
        );

        SecretKey secretKey = configuration.jwtSecretKey(properties);
        encoder = configuration.jwtEncoder(secretKey);
        decoder = configuration.jwtDecoder(secretKey, properties);
    }

    @Test
    void shouldEncodeAndDecodeValidToken() {
        Instant now = Instant.now();
        String token = encode(
                encoder,
                ISSUER,
                AUDIENCE,
                now,
                now.plus(Duration.ofMinutes(15))
        );

        Jwt decoded = decoder.decode(token);

        assertThat(decoded.getSubject()).isEqualTo("user-10001");
        assertThat(decoded.getClaimAsString("iss")).isEqualTo(ISSUER);
        assertThat(decoded.getAudience()).contains(AUDIENCE);
        assertThat(decoded.getClaimAsStringList("roles"))
                .containsExactly("ROLE_USER");
        assertThat(decoded.getExpiresAt()).isAfter(now);
    }

    @Test
    void shouldRejectTokenWithWrongIssuer() {
        Instant now = Instant.now();
        String token = encode(
                encoder,
                "other-system",
                AUDIENCE,
                now,
                now.plus(Duration.ofMinutes(15))
        );

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtValidationException.class);
    }

    @Test
    void shouldRejectTokenWithWrongAudience() {
        Instant now = Instant.now();
        String token = encode(
                encoder,
                ISSUER,
                "other-audience",
                now,
                now.plus(Duration.ofMinutes(15))
        );

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtValidationException.class);
    }

    @Test
    void shouldRejectExpiredToken() {
        Instant now = Instant.now();
        String token = encode(
                encoder,
                ISSUER,
                AUDIENCE,
                now.minus(Duration.ofMinutes(10)),
                now.minus(Duration.ofMinutes(5))
        );

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtValidationException.class);
    }

    @Test
    void shouldRejectTokenSignedWithDifferentKey() {
        JwtProperties otherProperties = createProperties(
                "abcdef0123456789abcdef0123456789"
        );
        SecretKey otherKey = configuration.jwtSecretKey(otherProperties);
        JwtEncoder otherEncoder = configuration.jwtEncoder(otherKey);

        Instant now = Instant.now();
        String token = encode(
                otherEncoder,
                ISSUER,
                AUDIENCE,
                now,
                now.plus(Duration.ofMinutes(15))
        );

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtException.class);
    }

    private String encode(
            JwtEncoder tokenEncoder,
            String issuer,
            String audience,
            Instant issuedAt,
            Instant expiresAt) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("user-10001")
                .audience(List.of(audience))
                .issuedAt(issuedAt)
                .notBefore(issuedAt)
                .expiresAt(expiresAt)
                .id("token-test-001")
                .claim("roles", List.of("ROLE_USER"))
                .build();

        return tokenEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    private JwtProperties createProperties(String rawSecret) {
        JwtProperties result = new JwtProperties();
        result.setIssuer(ISSUER);
        result.setAudience(AUDIENCE);
        result.setAccessTokenTtl(Duration.ofMinutes(15));
        result.setRefreshTokenTtl(Duration.ofDays(30));
        result.setAdminAccessTokenTtl(Duration.ofMinutes(10));
        result.setSecret(Base64.getEncoder().encodeToString(
                rawSecret.getBytes(StandardCharsets.UTF_8)
        ));
        return result;
    }
}
