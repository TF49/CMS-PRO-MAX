package com.example.cms.common.annotation;

import java.lang.annotation.*;

/**
 * API限流注解
 * 用于标记需要进行限流的接口
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {
    
    /**
     * 限流key前缀
     */
    String key() default "";
    
    /**
     * 时间窗口（秒）
     */
    int period() default 60;
    
    /**
     * 限制次数
     */
    int limit() default 10;
    
    /**
     * 限流类型
     */
    LimitType limitType() default LimitType.IP;
    
    /**
     * 限流类型枚举
     */
    enum LimitType {
        /**
         * 按IP限流
         */
        IP,
        /**
         * 按用户限流
         */
        USER,
        /**
         * 全局限流
         */
        ALL
    }
}
