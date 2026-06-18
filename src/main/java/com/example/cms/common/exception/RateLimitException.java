package com.example.cms.common.exception;

/**
 * 限流异常
 * 当请求超过限流阈值时抛出
 */
public class RateLimitException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    private int code = 429;
    
    public RateLimitException(String message) {
        super(message);
    }
    
    public RateLimitException(int code, String message) {
        super(message);
        this.code = code;
    }
    
    public int getCode() {
        return code;
    }
}
