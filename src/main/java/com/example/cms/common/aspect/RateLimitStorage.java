package com.example.cms.common.aspect;

/**
 * 限流存储接口
 * 抽象限流计数器的存储实现，支持切换 Redis 等外部存储
 */
public interface RateLimitStorage {

    /**
     * 尝试获取请求许可
     *
     * @param key    限流 key
     * @param period 时间窗口（秒）
     * @param limit  窗口内最大请求数
     * @return true 表示允许通过，false 表示触发限流
     */
    boolean tryAcquire(String key, int period, int limit);

    /**
     * 清理已过期的计数器
     */
    void cleanupExpired();
}