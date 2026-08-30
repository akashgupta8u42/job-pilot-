package com.jobpilot.security;

import com.jobpilot.model.enums.Role;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private static final String TEST_SECRET = "c2VjdXJlLWpvYnBpbG90LWp3dC1zZWNyZXQta2V5LTIwMjYtYXVndXN0LXBsYWNlbWVudA==";
    private static final long ACCESS_EXPIRATION_MS = 60000; // 1 minute

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(TEST_SECRET, ACCESS_EXPIRATION_MS);
    }

    @Test
    @DisplayName("Should generate a valid JWT token with expected claims")
    void shouldGenerateValidToken() {
        UUID userId = UUID.randomUUID();
        String email = "test.user@example.com";
        String role = Role.ROLE_USER.name();

        String token = jwtTokenProvider.generateAccessToken(userId, email, role);

        assertThat(token).isNotBlank();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUserIdFromToken(token)).isEqualTo(userId);
        assertThat(jwtTokenProvider.getEmailFromToken(token)).isEqualTo(email);

        Claims claims = jwtTokenProvider.getClaims(token);
        assertThat(claims.get("role", String.class)).isEqualTo(role);
        assertThat(claims.getSubject()).isEqualTo(userId.toString());
    }

    @Test
    @DisplayName("Should generate token from UserPrincipal")
    void shouldGenerateTokenFromUserPrincipal() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(
                userId,
                "principal@example.com",
                "encodedPassword",
                Role.ROLE_USER,
                Collections.emptyList()
        );

        String token = jwtTokenProvider.generateAccessToken(principal);

        assertThat(token).isNotBlank();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUserIdFromToken(token)).isEqualTo(userId);
        assertThat(jwtTokenProvider.getEmailFromToken(token)).isEqualTo("principal@example.com");
    }

    @Test
    @DisplayName("Should return false for invalid token")
    void shouldReturnFalseForInvalidToken() {
        assertThat(jwtTokenProvider.validateToken("invalid.token.structure")).isFalse();
        assertThat(jwtTokenProvider.validateToken("")).isFalse();
        assertThat(jwtTokenProvider.validateToken(null)).isFalse();
    }

    @Test
    @DisplayName("Should return false for expired token")
    void shouldReturnFalseForExpiredToken() {
        // Create token provider with 0ms expiration
        JwtTokenProvider expiredProvider = new JwtTokenProvider(TEST_SECRET, -1000);
        String expiredToken = expiredProvider.generateAccessToken(UUID.randomUUID(), "expired@example.com", "ROLE_USER");

        assertThat(jwtTokenProvider.validateToken(expiredToken)).isFalse();
    }
}
