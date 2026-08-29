package com.referral.security;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "auth.session-store", havingValue = "redis")
public class RedisTokenSessionStore implements TokenSessionStore {
    private static final String TOKEN_PREFIX = "auth:token:";
    private static final String USER_PREFIX = "auth:user:";
    private final StringRedisTemplate redis;

    @Override
    public void activate(String tokenId, Long userId, long ttlMillis) {
        Duration ttl = Duration.ofMillis(Math.max(1000, ttlMillis));
        redis.opsForValue().set(TOKEN_PREFIX + tokenId, userId.toString(), ttl);
        String userKey = USER_PREFIX + userId;
        redis.opsForSet().add(userKey, tokenId);
        redis.expire(userKey, ttl);
    }

    @Override
    public boolean isActive(String tokenId, Long userId) {
        return userId.toString().equals(redis.opsForValue().get(TOKEN_PREFIX + tokenId));
    }

    @Override
    public void revoke(String tokenId, Long userId) {
        redis.delete(TOKEN_PREFIX + tokenId);
        redis.opsForSet().remove(USER_PREFIX + userId, tokenId);
    }

    @Override
    public void revokeAll(Long userId) {
        String userKey = USER_PREFIX + userId;
        Set<String> tokenIds = redis.opsForSet().members(userKey);
        if (tokenIds != null && !tokenIds.isEmpty()) {
            tokenIds.forEach(tokenId -> redis.delete(TOKEN_PREFIX + tokenId));
        }
        redis.delete(userKey);
    }
}
