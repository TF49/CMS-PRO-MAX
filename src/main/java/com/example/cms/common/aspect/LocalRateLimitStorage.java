package com.example.cms.common.aspect;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 基于内存的限流存储实现
 * 当前使用 ConcurrentHashMap 实现，适合单实例部署。
 * 未来可新增 RedisRateLimitStorage 实现以支持分布式限流。
 */
@Component
public class LocalRateLimitStorage implements RateLimitStorage {

    private final Map<String, RateCounter> counterMap = new ConcurrentHashMap<>();

    @Override
    public boolean tryAcquire(String key, int period, int limit) {
        long now = System.currentTimeMillis();
        long expireTime = now + period * 1000L;

        RateCounter counter = counterMap.compute(key, (k, v) -> {
            if (v == null || v.expireTime < now) {
                return new RateCounter(new AtomicInteger(1), expireTime);
            }
            v.count.incrementAndGet();
            return v;
        });

        return counter.count.get() <= limit;
    }

    @Override
    public void cleanupExpired() {
        long now = System.currentTimeMillis();
        counterMap.entrySet().removeIf(entry -> entry.getValue().expireTime < now);
    }

    private static class RateCounter {
        AtomicInteger count;
        long expireTime;

        RateCounter(AtomicInteger count, long expireTime) {
            this.count = count;
            this.expireTime = expireTime;
        }
    }
}