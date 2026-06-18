package com.example.cms.common.aspect;

/**
 * 幂等防重存储接口
 * 抽象幂等凭证的存储，方便将来无缝切换为 Redis 实现
 */
public interface IdempotentStorage {

    /**
     * 尝试获取幂等凭证（防重锁）
     *
     * @param key           幂等 key
     * @param expireSeconds 过期时间（秒）
     * @return true 表示成功获取（首次请求），false 表示已被占用（重复请求）
     */
    boolean tryAcquire(String key, int expireSeconds);

    /**
     * 释放幂等凭证（锁）
     *
     * @param key 幂等 key
     */
    void release(String key);

    /**
     * 清理已过期的凭证
     */
    void cleanupExpired();
}
