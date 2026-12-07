package com.lifelink.service;

import com.lifelink.config.AppProperties;
import com.lifelink.exception.UnauthorizedException;
import com.lifelink.model.RefreshToken;
import com.lifelink.model.User;
import com.lifelink.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Issues, rotates and revokes opaque refresh tokens. Only SHA-256 hashes are
 * persisted. A replayed (already rotated) token revokes the whole family,
 * which limits the damage of a stolen token.
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final AppProperties properties;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repository, AppProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public record RotatedToken(User user, String rawToken) {
    }

    @Transactional
    public String issue(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(RefreshToken.builder()
                .user(user)
                .tokenHash(sha256(raw))
                .expiresAt(Instant.now().plus(properties.jwt().refreshExpirationDays(), ChronoUnit.DAYS))
                .build());
        return raw;
    }

    @Transactional
    public RotatedToken rotate(String rawToken) {
        RefreshToken token = repository.findByTokenHash(sha256(rawToken))
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        if (Boolean.TRUE.equals(token.getRevoked())) {
            // Reuse of a rotated token: assume theft and revoke every session.
            repository.revokeAllForUser(token.getUser());
            throw new UnauthorizedException("Refresh token already used");
        }
        if (!token.isActive()) {
            throw new UnauthorizedException("Refresh token expired");
        }
        token.setRevoked(true);
        repository.save(token);
        return new RotatedToken(token.getUser(), issue(token.getUser()));
    }

    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(sha256(rawToken)).ifPresent(token -> {
            token.setRevoked(true);
            repository.save(token);
        });
    }

    @Transactional
    public void revokeAll(User user) {
        repository.revokeAllForUser(user);
    }

    static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
