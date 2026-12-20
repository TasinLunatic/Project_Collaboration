package com.projectkanban.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Creates and validates HS256 JWT access tokens (jjwt 0.12 API).
 *
 * <p>The signing secret comes from the environment (JWT_SECRET) — it is
 * never present in source code or in the frontend. The application refuses
 * to start if the secret is missing or shorter than 32 characters.</p>
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-ms}") long expirationMs) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret (JWT_SECRET) must be at least 32 characters. "
                            + "Copy backend/.env.example.properties to backend/.env.properties "
                            + "and set a strong JWT_SECRET.");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    /** Creates a token valid for the configured lifetime. */
    public String generateToken(Long userId, String username) {
        return generateToken(userId, username, expirationMs);
    }

    /** Package-private overload with an explicit lifetime (used by tests). */
    String generateToken(Long userId, String username, long ttlMs) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(ttlMs)))
                .signWith(key)
                .compact();
    }

    /** Returns the user id from the token, or throws if invalid. */
    public Long extractUserId(String token) {
        return Long.valueOf(parse(token).getSubject());
    }

    /** True only if the signature is valid and the token has not expired. */
    public boolean isTokenValid(String token) {
        try {
            parse(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
