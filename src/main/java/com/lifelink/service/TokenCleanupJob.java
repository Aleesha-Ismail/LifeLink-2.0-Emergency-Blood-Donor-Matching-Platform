package com.lifelink.service;

import com.lifelink.repository.PasswordResetTokenRepository;
import com.lifelink.repository.RefreshTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Periodically removes expired refresh and password-reset tokens so the
 * tables don't grow unbounded.
 */
@Component
public class TokenCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(TokenCleanupJob.class);

    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    public TokenCleanupJob(RefreshTokenRepository refreshTokenRepository,
                           PasswordResetTokenRepository passwordResetTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT5M")
    @Transactional
    public void purgeExpiredTokens() {
        Instant cutoff = Instant.now();
        int refresh = refreshTokenRepository.deleteExpired(cutoff);
        int reset = passwordResetTokenRepository.deleteExpired(cutoff);
        if (refresh + reset > 0) {
            log.info("Purged {} expired refresh tokens and {} password reset tokens",
                    refresh, reset);
        }
    }
}
