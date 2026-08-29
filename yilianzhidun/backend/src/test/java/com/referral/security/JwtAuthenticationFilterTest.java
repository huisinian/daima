package com.referral.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.servlet.FilterChain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void restoresValidJwtSessionAfterApplicationRestart() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        TokenSessionStore sessions = mock(TokenSessionStore.class);
        FilterChain chain = mock(FilterChain.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil, sessions);
        MockHttpServletRequest request = requestWithBearerToken("valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtUtil.validateToken("valid-token")).thenReturn(true);
        when(jwtUtil.getUserId("valid-token")).thenReturn(42L);
        when(jwtUtil.getTokenId("valid-token")).thenReturn("session-42");
        when(jwtUtil.getRemainingTtlMillis("valid-token")).thenReturn(60_000L);
        when(jwtUtil.getRole("valid-token")).thenReturn("SUPERVISOR");
        when(sessions.isActive("session-42", 42L)).thenReturn(false);

        filter.doFilter(request, response, chain);

        verify(sessions).activate("session-42", 42L, 60_000L);
        verify(chain).doFilter(request, response);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(42L, authentication.getPrincipal());
        assertEquals("ROLE_SUPERVISOR", authentication.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void doesNotRestoreJwtWithoutRemainingTtl() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        TokenSessionStore sessions = mock(TokenSessionStore.class);
        FilterChain chain = mock(FilterChain.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil, sessions);
        MockHttpServletRequest request = requestWithBearerToken("expired-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtUtil.validateToken("expired-token")).thenReturn(true);
        when(jwtUtil.getUserId("expired-token")).thenReturn(42L);
        when(jwtUtil.getTokenId("expired-token")).thenReturn("expired-session");
        when(jwtUtil.getRemainingTtlMillis("expired-token")).thenReturn(0L);
        when(sessions.isActive("expired-session", 42L)).thenReturn(false);

        filter.doFilter(request, response, chain);

        verify(sessions, never()).activate("expired-session", 42L, 0L);
        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private MockHttpServletRequest requestWithBearerToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }
}
