package com.sunny.qxshop.common.security;

import com.sunny.qxshop.common.web.RequestIdFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityTestController.class)
@Import({
        SecurityConfig.class,
        JwtConfiguration.class,
        JwtTokenService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        RequestIdFilter.class
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    /**
     * 测试公开接口
     * @throws Exception
     */
    @Test
    void shouldAllowPublicEndpointWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/v1/public/ping")
                        .header("X-Request-Id", "request-12345678"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "X-Request-Id",
                        "request-12345678"
                ))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.requestId")
                        .value("request-12345678"));
    }

    /**
     * 测试未登录访问
     * @throws Exception
     */
    @Test
    void shouldReturn401WhenProtectedEndpointHasNoAuthentication()
            throws Exception {

        mockMvc.perform(get("/api/v1/users/me")
                        .header("X-Request-Id", "request-unauthorized-001"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message")
                        .value("尚未登录或令牌无效"))
                .andExpect(jsonPath("$.requestId")
                        .value("request-unauthorized-001"));
    }
    /**
     * 测试登录没权限
     *
     */
    @Test
    void shouldReturn403WhenUserAccessesAdminEndpoint()
            throws Exception {

        mockMvc.perform(get("/api/v1/admin/test")
                        .with(user("user-1").roles("USER"))
                        .header(
                                "X-Request-Id",
                                "request-forbidden-001"
                        ))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message")
                        .value("没有操作权限"))
                .andExpect(jsonPath("$.requestId")
                        .value("request-forbidden-001"));
    }
    /**
     * 测试管理员访问后台
     */
    @Test
    void shouldAllowAdminToAccessAdminEndpoint()
            throws Exception {

        mockMvc.perform(get("/api/v1/admin/test")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.role").value("ADMIN"));
    }

    /**
     * 使用真实 JwtTokenService 签发的用户 Access Token 访问受保护接口。
     */
    @Test
    void shouldAuthenticateRealUserBearerToken() throws Exception {
        IssuedToken token = jwtTokenService.issueUserAccessToken(
                10001L,
                "USR-10001"
        );

        mockMvc.perform(get("/api/v1/users/me")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + token.value()
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username")
                        .value("test-user"));
    }

    /**
     * 管理员 Token 中的 ROLE_ADMIN 应被转换并允许访问后台接口。
     */
    @Test
    void shouldAuthenticateRealAdminBearerToken() throws Exception {
        IssuedToken token = jwtTokenService.issueAdminAccessToken(
                90001L,
                "ADM-10001",
                List.of("ROLE_ADMIN", "product:read")
        );

        mockMvc.perform(get("/api/v1/admin/test")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + token.value()
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.role").value("ADMIN"));
    }

    /**
     * 用户 Token 虽然有效，但没有 ROLE_ADMIN，因此访问后台应返回 403。
     */
    @Test
    void shouldRejectRealUserBearerTokenOnAdminEndpoint()
            throws Exception {
        IssuedToken token = jwtTokenService.issueUserAccessToken(
                10001L,
                "USR-10001"
        );

        mockMvc.perform(get("/api/v1/admin/test")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + token.value()
                        ))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    /**
     * 无法验签或解析的 Bearer Token 应返回 401。
     */
    @Test
    void shouldRejectInvalidBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer invalid.jwt.token"
                        ))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    /**
     * Refresh Token 只能调用刷新接口，不能作为业务访问令牌。
     */
    @Test
    void shouldRejectRefreshTokenAsBearerToken() throws Exception {
        IssuedToken token = jwtTokenService.issueRefreshToken(
                10001L,
                "USR-10001",
                50001L
        );

        mockMvc.perform(get("/api/v1/users/me")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + token.value()
                        ))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }
}
