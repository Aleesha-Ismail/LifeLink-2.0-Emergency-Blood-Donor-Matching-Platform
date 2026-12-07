package com.lifelink.service;

import com.lifelink.config.AppProperties;
import com.lifelink.dto.PasswordResetIssued;
import com.lifelink.exception.BadRequestException;
import com.lifelink.model.PasswordResetToken;
import com.lifelink.model.User;
import com.lifelink.repository.PasswordResetTokenRepository;
import com.lifelink.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class PasswordResetService {

    private static final int TOKEN_TTL_MINUTES = 30;
    private static final String GENERIC_MESSAGE =
            "If that email is registered, a password reset link has been sent";

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final MailNotifier mailNotifier;
    private final AppProperties properties;
    private final AuditService auditService;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(UserRepository userRepository,
                                PasswordResetTokenRepository tokenRepository,
                                PasswordEncoder passwordEncoder,
                                RefreshTokenService refreshTokenService,
                                MailNotifier mailNotifier,
                                AppProperties properties,
                                AuditService auditService) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.mailNotifier = mailNotifier;
        this.properties = properties;
        this.auditService = auditService;
    }

    /**
     * Always returns the same generic message to avoid email enumeration.
     */
    @Transactional
    public PasswordResetIssued request(String email) {
        User user = userRepository.findByEmail(email.toLowerCase()).orElse(null);
        if (user == null) {
            return new PasswordResetIssued(GENERIC_MESSAGE, null);
        }
        tokenRepository.invalidateAllForUser(user);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenRepository.save(PasswordResetToken.builder()
                .user(user)
                .tokenHash(RefreshTokenService.sha256(raw))
                .expiresAt(Instant.now().plus(TOKEN_TTL_MINUTES, ChronoUnit.MINUTES))
                .build());
        mailNotifier.send(user.getEmail(), "LifeLink: password reset",
                "Use this token to reset your password (valid %d minutes): %s"
                        .formatted(TOKEN_TTL_MINUTES, raw));
        auditService.record(user.getEmail(), "PASSWORD_RESET_REQUESTED", "User", user.getId());
        String devToken = properties.notifications().exposeDevTokens() ? raw : null;
        return new PasswordResetIssued(GENERIC_MESSAGE, devToken);
    }

    @Transactional
    public void confirm(String rawToken, String newPassword) {
        PasswordResetToken token = tokenRepository.findByTokenHash(RefreshTokenService.sha256(rawToken))
                .orElseThrow(() -> new BadRequestException("Invalid password reset token"));
        if (!token.isUsable()) {
            throw new BadRequestException("Password reset token expired or already used");
        }
        token.setUsed(true);
        tokenRepository.save(token);
        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        refreshTokenService.revokeAll(user);
        auditService.record(user.getEmail(), "PASSWORD_RESET", "User", user.getId());
    }
}
