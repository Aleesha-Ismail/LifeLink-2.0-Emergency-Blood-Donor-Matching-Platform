package com.lifelink.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Strongly-typed application settings bound from {@code lifelink.*} properties.
 * Fails fast at startup when a required value is missing or invalid.
 */
@Validated
@ConfigurationProperties(prefix = "lifelink")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Cors cors,
        @Valid @NotNull RateLimit rateLimit,
        @Valid @NotNull Notifications notifications,
        @Valid @NotNull Matching matching,
        @Valid @NotNull Donor donor) {

    public record Jwt(
            @NotBlank String secret,
            @Positive long accessExpirationMs,
            @Positive int refreshExpirationDays) {
    }

    public record Cors(@NotEmpty List<@NotBlank String> allowedOrigins) {
    }

    public record RateLimit(
            boolean enabled,
            @Positive int maxRequests,
            @Positive int windowSeconds) {
    }

    public record Notifications(
            boolean mailEnabled,
            @Email String fromAddress,
            boolean exposeDevTokens) {
    }

    public record Matching(
            @Positive double defaultRadiusKm,
            @Positive double maxRadiusKm) {
    }

    public record Donor(@PositiveOrZero int cooldownDays) {
    }
}
