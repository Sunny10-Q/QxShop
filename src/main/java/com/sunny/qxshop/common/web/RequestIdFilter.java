package com.sunny.qxshop.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 为每个 HTTP 请求建立链路标识，并将其同时写入日志上下文和响应头。
 *
 * <p>一个请求可能经过 Controller、Service、Mapper 等多个位置。requestId
 * 可以把这些位置产生的日志关联起来，方便追踪一次请求的完整处理过程。</p>
 *
 * <p>{@link OncePerRequestFilter} 保证一次请求只执行一次过滤逻辑；
 * {@code @Component} 让 Spring 自动注册过滤器；{@code @Order} 将它安排在
 * 过滤器链最前面，使后续日志尽早拥有 requestId。</p>
 *
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    /** 客户端传入、服务端返回 requestId 时使用的 HTTP 请求头名称。 */
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    /** requestId 放入 SLF4J MDC 日志上下文时使用的键名。 */
    public static final String REQUEST_ID_MDC_KEY = "requestId";

    // 限制客户端 requestId 的长度，避免空值或超长请求头污染日志。
    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 64;

    // 只允许字母、数字、横线和下划线，防止换行等特殊字符污染日志。
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9_-]+");

    /**
     * 每个 HTTP 请求进入应用时执行的过滤逻辑。
     *
     * @param request 当前 HTTP 请求
     * @param response 当前 HTTP 响应
     * @param filterChain 后续过滤器和 Controller 组成的调用链
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        // 优先使用客户端传入的合法 requestId；没有提供或格式非法时生成 UUID。
        String requestId = resolveRequestId(request.getHeader(REQUEST_ID_HEADER));

        // 放入 MDC 后，本次请求当前线程产生的日志都会自动带上 requestId。
        MDC.put(REQUEST_ID_MDC_KEY, requestId);

        // 把 requestId 返回给调用方，出现问题时可以凭此 ID 查找服务端日志。
        response.setHeader(REQUEST_ID_HEADER, requestId);
        try {
            // 继续执行后面的安全过滤器、Controller 和业务代码。
            filterChain.doFilter(request, response);
        } finally {
            // Web 服务器会重复使用线程。如果不清理，下一次请求可能继承错误的 ID。
            // finally 能保证即使业务代码抛出异常，也一定执行清理。
            MDC.remove(REQUEST_ID_MDC_KEY);
        }
    }

    /**
     * 校验客户端传入的 requestId，不合法时生成新的 UUID。
     *
     * @param candidate X-Request-Id 请求头的原始值，可能为 null
     * @return 可以安全写入响应头和日志的 requestId
     */
    private String resolveRequestId(String candidate) {
        // 必须同时满足：非空、长度合适、只包含允许的字符。
        if (candidate != null
                && candidate.length() >= MIN_LENGTH
                && candidate.length() <= MAX_LENGTH
                && SAFE_REQUEST_ID.matcher(candidate).matches()) {
            return candidate;
        }

        // UUID 示例：550e8400-e29b-41d4-a716-446655440000。
        return UUID.randomUUID().toString();
    }
}
