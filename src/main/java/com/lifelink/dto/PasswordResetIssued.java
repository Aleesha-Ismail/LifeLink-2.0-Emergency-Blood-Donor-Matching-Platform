package com.lifelink.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Generic response for password-reset requests. {@code devToken} is only
 * populated when {@code lifelink.notifications.expose-dev-tokens} is enabled
 * (development profile) because no real email is sent there.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PasswordResetIssued(String message, String devToken) {
}
