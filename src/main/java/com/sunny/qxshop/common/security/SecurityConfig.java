package com.sunny.qxshop.common.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 定义接口公开/哪些接口需要登录
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    //添加密码加密器
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /**
     * 将 JWT 中自定义的 authorities Claim 转换为 Spring Security 权限。
     */
    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        // 默认转换器读取 scope/scp；QxShop 将角色和权限保存在 authorities。
        authoritiesConverter.setAuthoritiesClaimName("authorities");

        // Token 中已经保存 ROLE_ADMIN、product:read 等完整权限名，不添加 SCOPE_ 前缀。
        authoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        // Authentication.getName() 返回 JWT 的 sub，即当前用户或管理员 ID。
        authenticationConverter.setPrincipalClaimName("sub");

        return jwt -> {
            // Resource Server 只接受 Access Token。
            // Refresh Token 即使签名和有效期正确，也只能用于刷新接口。
            if (!"access".equals(jwt.getClaimAsString("token_type"))) {
                throw new OAuth2AuthenticationException(
                        new OAuth2Error(
                                "invalid_token",
                                "该令牌不能用于访问业务接口",
                                null
                        )
                );
            }
            return authenticationConverter.convert(jwt);
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler,
            Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter
    ) throws Exception {

        http
                // 使用 JWT，不依赖 Cookie Session，因此关闭 CSRF。
                .csrf(AbstractHttpConfigurer::disable)

                // 关闭 Spring 默认的 HTML 登录页。
                .formLogin(AbstractHttpConfigurer::disable)

                // 关闭浏览器 Basic Auth 用户名密码弹窗。
                .httpBasic(AbstractHttpConfigurer::disable)

                // 后端不创建和保存 HttpSession。
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // 接入刚才编写的 401 和 403 JSON 处理器。
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )

                // 启用 Bearer JWT：读取 Authorization 请求头、验证 Token 并建立登录身份。
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )

                // 定义接口访问权限。
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/api/v1/auth/**",
                                "/api/v1/public/**",
                                "/api/v1/products/**",
                                "/api/v1/categories/**",
                                "/api/v1/banners/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/error"
                        ).permitAll()

                        .requestMatchers("/api/v1/admin/**")
                        .hasRole("ADMIN")

                        .anyRequest()
                        .authenticated()
                );

        return http.build();
    }

}
