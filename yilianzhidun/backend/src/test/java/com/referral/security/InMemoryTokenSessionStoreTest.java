package com.referral.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryTokenSessionStoreTest {
    @Test
    void tokenCanBeActivatedRevokedAndRevokedForEntireUser() {
        InMemoryTokenSessionStore store = new InMemoryTokenSessionStore();
        store.activate("one", 7L, 60_000);
        store.activate("two", 7L, 60_000);

        assertTrue(store.isActive("one", 7L));
        assertFalse(store.isActive("one", 8L));
        store.revoke("one", 7L);
        assertFalse(store.isActive("one", 7L));
        assertTrue(store.isActive("two", 7L));

        store.revokeAll(7L);
        assertFalse(store.isActive("two", 7L));
    }

    @Test
    void expiredTokenIsRejected() throws InterruptedException {
        InMemoryTokenSessionStore store = new InMemoryTokenSessionStore();
        store.activate("expired", 9L, 1);
        Thread.sleep(5);
        assertFalse(store.isActive("expired", 9L));
    }
}
