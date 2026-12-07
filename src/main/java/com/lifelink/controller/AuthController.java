package com.lifelink.controller;

import com.lifelink.dto.ApiMessage;
import com.lifelink.dto.AuthRequest;
import com.lifelink.dto.AuthResponse;
import com.lifelink.dto.LogoutRequest;
import com.lifelink.dto.PasswordResetConfirm;
import com.lifelink.dto.PasswordResetIssued;
import com.lifelink.dto.PasswordResetRequest;
import com.lifelink.dto.RefreshRequest;
import com.lifelink.dto.RegisterRequest;
import com.lifelink.service.AuthService;
import com.lifelink.service.PasswordResetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Registration, login, token refresh and password reset")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user (defaults to DONOR role)")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and receive access and refresh tokens")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Exchange a refresh token for a new token pair (rotates the refresh token)")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke a refresh token")
    public ResponseEntity<ApiMessage> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.ok(new ApiMessage("Logged out"));
    }

    @PostMapping("/password-reset")
    @Operation(summary = "Request a password reset token")
    public ResponseEntity<PasswordResetIssued> requestPasswordReset(
            @Valid @RequestBody PasswordResetRequest request) {
        return ResponseEntity.ok(passwordResetService.request(request.email()));
    }

    @PostMapping("/password-reset/confirm")
    @Operation(summary = "Set a new password with a reset token")
    public ResponseEntity<ApiMessage> confirmPasswordReset(
            @Valid @RequestBody PasswordResetConfirm request) {
        passwordResetService.confirm(request.token(), request.newPassword());
        return ResponseEntity.ok(new ApiMessage("Password updated"));
    }
}
