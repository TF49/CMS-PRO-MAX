package com.example.cms.common.aspect;

import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 本地内存实现的幂等存储
 * 适用于单机环境。分布式环境请使用 Redis 存储实现。
 */
@Component
public class LocalIdempotentStorage implements IdempotentStorage {

    private final Map<String, Long> lockMap = new ConcurrentHashMap<>();

    @Override
    public boolean tryAcquire(String key, int expireSeconds) {
        long now = System.currentTimeMillis();
        long expireTime = now + expireSeconds * 1000L;

        // 原子性检查并放入 Map
        Long previousExpire = lockMap.compute(key, (k, v) -> {
            if (v == null || v < now) {
                // 不存在或者已过期，可重新获取
                return expireTime;
            }
            // 仍在有效期内，返回原有的过期时间
            return v;
        });

        // 如果计算出来的过期时间刚好等于我们设定的 expireTime，说明是新加的或者过期的被重新赋值了，即获取成功
        return previousExpire == expireTime;
    }

    @Override
    public void release(String key) {
        lockMap.remove(key);
    }

    @Override
    public void cleanupExpired() {
        long now = System.currentTimeMillis();
        lockMap.entrySet().removeIf(entry -> entry.getValue() < now);
    }
}
