package com.referral.security;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {
    @Test
    void generatedTokenCarriesServerControlledIdentityAndRejectsTampering() {
        JwtUtil jwt = new JwtUtil();
        ReflectionTestUtils.setField(jwt, "secret", "unit-test-secret-with-more-than-thirty-two-bytes");
        ReflectionTestUtils.setField(jwt, "expiration", 60_000L);

        String token = jwt.generateToken(42L, "doctor", "DOCTOR");
        assertTrue(jwt.validateToken(token));
        assertEquals(42L, jwt.getUserId(token));
        assertEquals("DOCTOR", jwt.getRole(token));
        assertFalse(jwt.validateToken(token + "x"));
    }
}
