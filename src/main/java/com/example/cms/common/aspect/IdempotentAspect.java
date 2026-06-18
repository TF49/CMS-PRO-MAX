package com.example.cms.common.aspect;

import com.example.cms.common.annotation.Idempotent;
import com.example.cms.common.exception.IdempotentException;
import com.example.cms.common.util.UserContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;

/**
 * 接口幂等防重切面
 */
@Aspect
@Component
public class IdempotentAspect {

    private static final Logger logger = LoggerFactory.getLogger(IdempotentAspect.class);

    @Autowired
    private IdempotentStorage idempotentStorage;

    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer nameDiscoverer = new DefaultParameterNameDiscoverer();

    public IdempotentAspect() {
        // 开启一个守护线程定期清理过期的幂等凭证
        Thread cleanupThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(30000); // 每30秒清理一次
                    if (idempotentStorage != null) {
                        idempotentStorage.cleanupExpired();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.error("清理过期幂等数据时发生错误", e);
                }
            }
        });
        cleanupThread.setDaemon(true);
        cleanupThread.start();
    }

    @Around("@annotation(com.example.cms.common.annotation.Idempotent)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        Idempotent idempotent = method.getAnnotation(Idempotent.class);

        if (idempotent == null) {
            return point.proceed();
        }

        String key = generateKey(point, method, idempotent);
        int expireSeconds = idempotent.expireSeconds();

        // 尝试获取幂等凭证
        if (!idempotentStorage.tryAcquire(key, expireSeconds)) {
            logger.warn("触发幂等防重限制，拒绝重复请求: key={}, message={}", key, idempotent.message());
            throw new IdempotentException(idempotent.message());
        }

        try {
            // 执行业务方法
            return point.proceed();
        } finally {
            // 无论执行成功或失败都释放锁，允许用户在结束或异常后重试。
            idempotentStorage.release(key);
        }
    }

    private String generateKey(ProceedingJoinPoint point, Method method, Idempotent idempotent) {
        String keyExpression = idempotent.key();
        String keyValue = "";

        if (!keyExpression.isEmpty()) {
            try {
                // 使用 SpEL 表达式解析
                Expression expr = parser.parseExpression(keyExpression);
                StandardEvaluationContext context = new StandardEvaluationContext();
                String[] params = nameDiscoverer.getParameterNames(method);
                Object[] args = point.getArgs();
                if (params != null && args != null) {
                    for (int i = 0; i < params.length; i++) {
                        context.setVariable(params[i], args[i]);
                    }
                }
                keyValue = expr.getValue(context, String.class);
            } catch (Exception e) {
                logger.error("解析 SpEL 表达式失败: expression={}", keyExpression, e);
            }
        }

        // 如果 SpEL 表达式为空或解析失败，使用默认生成策略：URI + userId (或 IP)
        if (keyValue == null || keyValue.isEmpty()) {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            String uri = "unknown_uri";
            String userIdentifier = "unknown_user";

            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                uri = request.getRequestURI();
                Long userId = UserContext.getCurrentUserId();
                if (userId != null) {
                    userIdentifier = userId.toString();
                } else {
                    userIdentifier = getClientIP(request);
                }
            }
            keyValue = uri + ":" + userIdentifier;
        }

        return "idempotent:" + keyValue;
    }

    private String getClientIP(HttpServletRequest request) {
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
}
