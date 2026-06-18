package com.example.cms.common.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * 统一异常返回格式: { code, message, data, success, traceId }
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private Map<String, Object> buildResponse(int code, String message, HttpStatus status) {
        Map<String, Object> response = new HashMap<>();
        response.put("code", code);
        response.put("message", message);
        response.put("success", false);
        response.put("traceId", getTraceId());
        return response;
    }

    private String getTraceId() {
        String traceId = MDC.get("traceId");
        return traceId != null ? traceId : UUID.randomUUID().toString();
    }

    /**
     * 处理参数校验异常 - @Valid 校验失败
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> handleValidationException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return new ResponseEntity<>(
                buildResponse(400, message, HttpStatus.BAD_REQUEST),
                HttpStatus.BAD_REQUEST
        );
    }

    /**
     * 处理约束校验异常 - @Validated 类级别校验失败
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));
        return new ResponseEntity<>(
                buildResponse(400, message, HttpStatus.BAD_REQUEST),
                HttpStatus.BAD_REQUEST
        );
    }

    /**
     * 处理权限不足异常
     */
    @ExceptionHandler(PermissionDeniedException.class)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> handlePermissionDeniedException(PermissionDeniedException e) {
        return new ResponseEntity<>(
                buildResponse(403, e.getMessage(), HttpStatus.FORBIDDEN),
                HttpStatus.FORBIDDEN
        );
    }

    /**
     * 处理Spring Security的AccessDeniedException
     */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> handleAccessDeniedException(AccessDeniedException e) {
        return new ResponseEntity<>(
                buildResponse(403, "权限不足，无法访问该资源", HttpStatus.FORBIDDEN),
                HttpStatus.FORBIDDEN
        );
    }

    /**
     * 处理限流异常
     */
    @ExceptionHandler(RateLimitException.class)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> handleRateLimitException(RateLimitException e) {
        return new ResponseEntity<>(
                buildResponse(429, e.getMessage(), HttpStatus.TOO_MANY_REQUESTS),
                HttpStatus.TOO_MANY_REQUESTS
        );
    }

    /**
     * 处理接口幂等防重异常
     */
    @ExceptionHandler(IdempotentException.class)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> handleIdempotentException(IdempotentException e) {
        return new ResponseEntity<>(
                buildResponse(409, e.getMessage(), HttpStatus.CONFLICT),
                HttpStatus.CONFLICT
        );
    }

    /**
     * 处理其他异常 - 异常脱敏,不暴露内部信息
     */
    @ExceptionHandler(Exception.class)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> handleException(Exception e) {
        logger.error("系统异常: traceId={}, error={}", getTraceId(), e.getMessage(), e);
        return new ResponseEntity<>(
                buildResponse(500, "系统内部错误，请稍后重试", HttpStatus.INTERNAL_SERVER_ERROR),
                HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}