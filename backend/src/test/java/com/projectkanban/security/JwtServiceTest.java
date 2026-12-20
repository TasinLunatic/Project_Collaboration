package com.projectkanban.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for JWT creation/validation — no Spring context needed.
 */
class JwtServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void generateAndExtract_roundTrip() {
        JwtService service = new JwtService(SECRET, 3600000);
        String token = service.generateToken(42L, "alice");

        assertThat(service.isTokenValid(token)).isTrue();
        assertThat(service.extractUserId(token)).isEqualTo(42L);
    }

    @Test
    void tamperedToken_isRejected() {
        JwtService service = new JwtService(SECRET, 3600000);
        String token = service.generateToken(1L, "alice");

        assertThat(service.isTokenValid(token + "x")).isFalse();
    }

    @Test
    void expiredToken_isRejected() {
        JwtService service = new JwtService(SECRET, 3600000);
        String expired = service.generateToken(1L, "alice", -1000L);

        assertThat(service.isTokenValid(expired)).isFalse();
    }

    @Test
    void tokenSignedWithDifferentSecret_isRejected() {
        JwtService serviceA = new JwtService(SECRET, 3600000);
        JwtService serviceB = new JwtService("abcdef0123456789abcdef0123456789", 3600000);
        String token = serviceA.generateToken(1L, "alice");

        assertThat(serviceB.isTokenValid(token)).isFalse();
    }

    @Test
    void missingOrShortSecret_isRejectedAtStartup() {
        assertThatThrownBy(() -> new JwtService("", 1000))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");

        assertThatThrownBy(() -> new JwtService("too-short", 1000))
                .isInstanceOf(IllegalStateException.class);
    }
}
