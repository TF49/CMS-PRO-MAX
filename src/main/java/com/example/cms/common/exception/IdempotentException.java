package com.example.cms.common.exception;

/**
 * 接口幂等防重异常
 * 当接口重复提交时抛出
 */
public class IdempotentException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    private int code = 409;
    
    public IdempotentException(String message) {
        super(message);
    }
    
    public IdempotentException(int code, String message) {
        super(message);
        this.code = code;
    }
    
    public int getCode() {
        return code;
    }
}
