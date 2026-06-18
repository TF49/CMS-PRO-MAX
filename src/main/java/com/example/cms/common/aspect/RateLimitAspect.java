package com.example.cms.common.aspect;

import com.example.cms.common.annotation.RateLimit;
import com.example.cms.common.exception.RateLimitException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;

/**
 * 限流切面
 * 通过 {@link RateLimitStorage} 接口实现可插拔的限流存储，默认使用内存实现。
 * 切换 Redis 时只需新增 RedisRateLimitStorage 实现类即可。
 */
@Aspect
@Component
public class RateLimitAspect {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitAspect.class);

    @Autowired
    private RateLimitStorage rateLimitStorage;

    public RateLimitAspect() {
        Thread cleanupThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(60000);
                    rateLimitStorage.cleanupExpired();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        cleanupThread.setDaemon(true);
        cleanupThread.start();
    }

    @Around("@annotation(com.example.cms.common.annotation.RateLimit)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        RateLimit rateLimit = method.getAnnotation(RateLimit.class);

        if (rateLimit == null) {
            return point.proceed();
        }

        String key = generateKey(rateLimit);
        int period = rateLimit.period();
        int limit = rateLimit.limit();

        if (!rateLimitStorage.tryAcquire(key, period, limit)) {
            String message = String.format("请求过于频繁，请%d秒后再试", period);
            logger.warn("限流触发: key={}, limit={}, period={}", key, limit, period);
            throw new RateLimitException(message);
        }

        return point.proceed();
    }

    private String generateKey(RateLimit rateLimit) {
        String prefix = rateLimit.key();
        if (prefix.isEmpty()) {
            prefix = "rate_limit";
        }

        String suffix;
        switch (rateLimit.limitType()) {
            case IP:
                suffix = getClientIP();
                break;
            case USER:
                suffix = getCurrentUser();
                break;
            case ALL:
            default:
                suffix = "all";
                break;
        }

        return prefix + ":" + suffix;
    }

    private String getClientIP() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return "unknown";
        }

        HttpServletRequest request = attributes.getRequest();
        String ip = request.getHeader("X-Forwarded-For");

        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }

        return ip;
    }

    private String getCurrentUser() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return "anonymous";
        }

        HttpServletRequest request = attributes.getRequest();
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            return token.substring(7, Math.min(token.length(), 20));
        }

        return "anonymous";
    }
}