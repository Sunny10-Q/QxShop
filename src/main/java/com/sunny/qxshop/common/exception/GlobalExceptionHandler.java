package com.sunny.qxshop.common.exception;

import com.sunny.qxshop.common.api.ApiResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器。
 *
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理主动抛出的业务异常。
     *
     * <p>例如商品不存在、库存不足、订单状态不允许修改时，Service 可以主动
     * 抛出 {@link BusinessException}，再由此方法返回对应的错误信息。</p>
     *
     * @param exception 业务代码主动抛出的异常
     * @return HTTP 状态码以及统一格式的失败响应
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException exception) {
        // 将 BusinessException 中保存的 400、404、409 等数字转换成 HTTP 状态。
        HttpStatus status = resolveHttpStatus(exception.getCode());

        // 业务异常属于预期内的业务失败，所以使用 warn 级别记录。
        log.warn("Business exception: code={}, message={}", exception.getCode(), exception.getMessage());

        // status 决定 HTTP 状态，body 决定前端最终收到的 JSON 内容。
        return ResponseEntity.status(status)
                .body(ApiResponse.failure(exception.getCode(), exception.getMessage()));
    }

    /**
     * 处理 @Valid 校验请求体失败。
     *
     * <p>例如 DTO 的 username 添加了 {@code @NotBlank}，请求却传入空字符串，
     * Spring 就会抛出 MethodArgumentNotValidException。</p>
     *
     * @param exception 请求体字段校验异常，其中可能包含多个字段错误
     * @return HTTP 400 和所有字段的错误提示
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException exception) {
        // 取出全部字段错误，将它们格式化、去重，然后使用分号拼成一条消息。
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::formatFieldError)
                .distinct()
                .collect(Collectors.joining("; "));

        // 如果异常中没有具体字段错误，则使用通用参数错误提示。
        if (message.isBlank()) {
            message = ErrorCode.VALIDATION_ERROR.getMessage();
        }
        return failure(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR, message);
    }

    /**
     * 处理 @Validated 校验路径参数和查询参数失败。
     *
     * <p>它与上一个方法的区别是：上一个主要处理 JSON DTO；这个方法主要处理
     * {@code /products/{id}} 中的 id，或者 {@code ?page=0} 这样的请求参数。</p>
     *
     * @param exception 路径参数或查询参数的约束异常
     * @return HTTP 400 和所有参数的错误提示
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolationException(
            ConstraintViolationException exception) {
        // 一个请求可能违反多个约束，所以遍历所有错误并合并成一条消息。
        String message = exception.getConstraintViolations()
                .stream()
                .map(this::formatConstraintViolation)
                .distinct()
                .collect(Collectors.joining("; "));

        if (message.isBlank()) {
            message = ErrorCode.VALIDATION_ERROR.getMessage();
        }
        return failure(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR, message);
    }

    /**
     * 处理 JSON 格式错误、字段类型错误等不可读请求体。
     *
     * <p>例如 JSON 缺少右括号，或者把数字字段传成无法转换的字符串。</p>
     *
     * @param exception Spring 无法解析请求体时抛出的异常
     * @return HTTP 400；不会把底层解析器的异常详情暴露给前端
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException exception) {
        // 详细解析错误只写日志，对外返回安全、易懂的固定提示。
        log.debug("Request body is not readable", exception);
        return failure(
                HttpStatus.BAD_REQUEST,
                ErrorCode.VALIDATION_ERROR,
                "请求体格式错误或字段类型不正确"
        );
    }

    /**
     * 处理已登录但权限不足。
     *
     * <p>例如普通用户访问后台接口，或者管理员缺少某项 RBAC 权限。</p>
     *
     * @param exception Spring Security 抛出的拒绝访问异常
     * @return HTTP 403 和统一的无权限响应
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(AccessDeniedException exception) {
        log.warn("Access denied: {}", exception.getMessage());
        return failure(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, ErrorCode.FORBIDDEN.getMessage());
    }

    /**
     * 处理请求路径不存在或静态资源不存在。
     *
     * <p>如果没有这个精确处理器，NoResourceFoundException 会进入最后的未知异常
     * 处理器并错误返回 500。资源不存在属于客户端请求的地址无效，应返回 404。</p>
     *
     * @param exception Spring MVC 找不到请求资源时抛出的异常
     * @return HTTP 404 和统一的资源不存在响应
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResourceFoundException(
            NoResourceFoundException exception) {
        log.warn(
                "Resource not found: method={}, path={}",
                exception.getHttpMethod(),
                exception.getResourcePath()
        );
        return failure(
                HttpStatus.NOT_FOUND,
                ErrorCode.RESOURCE_NOT_FOUND,
                ErrorCode.RESOURCE_NOT_FOUND.getMessage()
        );
    }

    /**
     * 兜底处理未知异常。详细异常只记录在服务端日志中，不返回给客户端。
     *
     * <p>没有被前面处理方法匹配的异常都会进入这里。它通常代表程序错误、
     * 数据库故障或其他未预料的问题。</p>
     *
     * @param exception 未被其他处理方法匹配的异常
     * @return HTTP 500 和安全的通用提示
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception exception) {
        // 服务端日志保留完整堆栈，方便开发人员定位问题。
        log.error("Unhandled exception", exception);

        // 不向前端返回 exception.getMessage()，避免泄露 SQL、路径或类名等内部信息。
        return failure(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.INTERNAL_ERROR,
                ErrorCode.INTERNAL_ERROR.getMessage()
        );
    }

    /**
     * 构造统一的失败响应，减少各异常处理方法中的重复代码。
     *
     * @param status HTTP 状态，例如 400、403 或 500
     * @param errorCode 项目定义的错误码
     * @param message 本次需要返回给前端的错误描述
     */
    private ResponseEntity<ApiResponse<Void>> failure(
            HttpStatus status,
            ErrorCode errorCode,
            String message) {
        return ResponseEntity.status(status)
                .body(ApiResponse.failure(errorCode.getCode(), message));
    }

    /**
     * 将一个 DTO 字段错误格式化为“字段名: 错误原因”。
     */
    private String formatFieldError(FieldError error) {
        String message = error.getDefaultMessage();
        return error.getField() + ": " + (message == null ? "参数不合法" : message);
    }

    /**
     * 将一个路径参数或查询参数错误格式化为“参数路径: 错误原因”。
     */
    private String formatConstraintViolation(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath() == null
                ? "parameter"
                : violation.getPropertyPath().toString();
        return path + ": " + violation.getMessage();
    }

    /**
     * 业务错误码当前使用 HTTP 风格的整数，因此可以直接映射到响应状态。
     * 无法识别的业务错误码统一按 400 处理，避免误报为服务端故障。
     *
     * @param code BusinessException 中保存的数字错误码
     * @return 对应的 HTTP 状态；无法识别时返回 400
     */
    private HttpStatus resolveHttpStatus(int code) {
        HttpStatus status = HttpStatus.resolve(code);
        return status == null ? HttpStatus.BAD_REQUEST : status;
    }
}
