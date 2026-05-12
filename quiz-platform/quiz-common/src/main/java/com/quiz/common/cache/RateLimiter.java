package com.quiz.common.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 接口限流器（基于Redis滑动窗口）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimiter {

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 检查是否允许请求
     * 
     * @param key 限流key（如：用户ID + 接口路径）
     * @param maxRequests 最大请求数
     * @param windowSeconds 时间窗口（秒）
     * @return 是否允许请求
     */
    public boolean tryAcquire(String key, int maxRequests, int windowSeconds) {
        try {
            long now = System.currentTimeMillis();
            long windowStart = now - windowSeconds * 1000L;

            // 移除过期的请求记录
            redisTemplate.opsForZSet().removeRangeByScore(key, 0, windowStart);

            // 获取当前窗口内的请求数
            Long count = redisTemplate.opsForZSet().count(key, windowStart, now);

            if (count != null && count >= maxRequests) {
                return false;  // 超过限流
            }

            // 以唯一成员写入当前请求，避免同毫秒请求相互覆盖
            String requestId = now + ":" + UUID.randomUUID();
            redisTemplate.opsForZSet().add(key, requestId, now);
            redisTemplate.expire(key, windowSeconds, TimeUnit.SECONDS);

            return true;
        } catch (Exception e) {
            log.warn("Redis限流失败，降级放行: {}", e.getMessage());
            return true;
        }
    }

    /**
     * 防重复提交检查
     * 
     * @param key 唯一标识（如：用户ID + 业务ID）
     * @param expireSeconds 过期时间（秒）
     * @return 是否允许提交
     */
    public boolean tryLock(String key, int expireSeconds) {
        try {
            Boolean success = redisTemplate.opsForValue().setIfAbsent(key, "LOCKED", expireSeconds, TimeUnit.SECONDS);
            return Boolean.TRUE.equals(success);
        } catch (Exception e) {
            log.warn("Redis防重复提交失败，降级处理: {}", e.getMessage());
            // Redis不可用时，允许提交（降级策略）
            return true;
        }
    }

    /**
     * 释放锁
     */
    public void releaseLock(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Redis释放锁失败: {}", e.getMessage());
        }
    }
}
