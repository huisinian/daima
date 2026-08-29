package com.referral.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ConditionalOnProperty(name = "auth.session-store", havingValue = "memory", matchIfMissing = true)
public class InMemoryTokenSessionStore implements TokenSessionStore {
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    @Override
    public void activate(String tokenId, Long userId, long ttlMillis) {
        sessions.put(tokenId, new Session(userId, System.currentTimeMillis() + ttlMillis));
    }

    @Override
    public boolean isActive(String tokenId, Long userId) {
        Session session = sessions.get(tokenId);
        if (session == null || !session.userId.equals(userId)) return false;
        if (session.expiresAt <= System.currentTimeMillis()) {
            sessions.remove(tokenId);
            return false;
        }
        return true;
    }

    @Override
    public void revoke(String tokenId, Long userId) {
        sessions.computeIfPresent(tokenId, (key, session) -> session.userId.equals(userId) ? null : session);
    }

    @Override
    public void revokeAll(Long userId) {
        sessions.entrySet().removeIf(entry -> entry.getValue().userId.equals(userId));
    }

    private static final class Session {
        private final Long userId;
        private final long expiresAt;

        private Session(Long userId, long expiresAt) {
            this.userId = userId;
            this.expiresAt = expiresAt;
        }
    }
}
