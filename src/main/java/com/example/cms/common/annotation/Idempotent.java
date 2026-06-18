package com.example.cms.common.annotation;

import java.lang.annotation.*;

/**
 * 接口幂等防重注解
 * 用于标记需要防重复提交的接口
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Idempotent {
    
    /**
     * SpEL表达式用于生成幂等Key。
     * 如果为空，默认使用 请求路径(URI) + 用户唯一标识(IP或User) 组合。
     */
    String key() default "";
    
    /**
     * 过期时间（秒），在此时间内重复提交会被拦截。
     * 默认 5 秒。
     */
    int expireSeconds() default 5;
    
    /**
     * 被拦截时的提示消息
     */
    String message() default "请勿重复提交";
}
