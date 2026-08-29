package com.referral.security;

public interface TokenSessionStore {
    void activate(String tokenId, Long userId, long ttlMillis);
    boolean isActive(String tokenId, Long userId);
    void revoke(String tokenId, Long userId);
    void revokeAll(Long userId);
}
