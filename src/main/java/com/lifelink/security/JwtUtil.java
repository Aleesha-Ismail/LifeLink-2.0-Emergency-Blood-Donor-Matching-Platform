package com.lifelink.security;

import com.lifelink.config.AppProperties;
import com.lifelink.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Creates and parses short-lived JWT access tokens. Refresh tokens are opaque
 * random values persisted (hashed) by {@code RefreshTokenService}.
 */
@Component
public class JwtUtil {

    static final String CLAIM_TYPE = "type";
    static final String TYPE_ACCESS = "access";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_USER_ID = "uid";

    private final SecretKey key;
    private final long accessExpirationMs;

    public JwtUtil(AppProperties properties) {
        byte[] keyBytes = Decoders.BASE64.decode(properties.jwt().secret());
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "lifelink.jwt.secret must decode to at least 256 bits (32 bytes) for HS256");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.accessExpirationMs = properties.jwt().accessExpirationMs();
    }

    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim(CLAIM_USER_ID, user.getId())
                .claim(CLAIM_TYPE, TYPE_ACCESS)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(accessExpirationMs)))
                .signWith(key)
                .compact();
    }

    /**
     * @throws JwtException when the token is malformed, expired or has a bad signature
     */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(String token) {
        return parse(token).getSubject();
    }

    public boolean isAccessToken(Claims claims) {
        return TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class));
    }

    public long getAccessExpirationMs() {
        return accessExpirationMs;
    }
}
