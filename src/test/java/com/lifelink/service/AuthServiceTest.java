package com.lifelink.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lifelink.dto.AuthRequest;
import com.lifelink.dto.AuthResponse;
import com.lifelink.dto.RegisterRequest;
import com.lifelink.exception.ConflictException;
import com.lifelink.exception.ForbiddenException;
import com.lifelink.exception.UnauthorizedException;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.UserRepository;
import com.lifelink.security.JwtUtil;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private AuditService auditService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtUtil,
                refreshTokenService, auditService);
    }

    private User donorUser(boolean enabled) {
        return User.builder().id(1L).email("donor@lifelink.test")
                .password("encoded").role(Role.DONOR).enabled(enabled).build();
    }

    @Test
    void registerCreatesDonorAndIssuesTokens() {
        when(userRepository.existsByEmail("new@lifelink.test")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(5L);
            return u;
        });
        when(jwtUtil.generateAccessToken(any(User.class))).thenReturn("access-token");
        when(refreshTokenService.issue(any(User.class))).thenReturn("refresh-token");
        when(jwtUtil.getAccessExpirationMs()).thenReturn(900_000L);

        AuthResponse response = authService.register(
                new RegisterRequest("New@LifeLink.test", "Password123!", "New Donor"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.DONOR);
        assertThat(saved.getValue().getEmail()).isEqualTo("new@lifelink.test");
        assertThat(saved.getValue().getPassword()).isEqualTo("encoded");
        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.role()).isEqualTo(Role.DONOR);
        assertThat(response.expiresIn()).isEqualTo(900L);
    }

    @Test
    void registerWithExistingEmailThrowsConflict() {
        when(userRepository.existsByEmail("dup@lifelink.test")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("dup@lifelink.test", "Password123!", null)))
                .isInstanceOf(ConflictException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void loginWithWrongPasswordThrowsUnauthorized() {
        when(userRepository.findByEmail("donor@lifelink.test"))
                .thenReturn(Optional.of(donorUser(true)));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(
                new AuthRequest("donor@lifelink.test", "wrong")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void loginForUnknownEmailThrowsUnauthorized() {
        when(userRepository.findByEmail("ghost@lifelink.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(
                new AuthRequest("ghost@lifelink.test", "whatever")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void loginForDisabledAccountThrowsForbidden() {
        when(userRepository.findByEmail("donor@lifelink.test"))
                .thenReturn(Optional.of(donorUser(false)));
        when(passwordEncoder.matches("Password123!", "encoded")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(
                new AuthRequest("donor@lifelink.test", "Password123!")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void loginIssuesTokensOnSuccess() {
        when(userRepository.findByEmail("donor@lifelink.test"))
                .thenReturn(Optional.of(donorUser(true)));
        when(passwordEncoder.matches("Password123!", "encoded")).thenReturn(true);
        when(jwtUtil.generateAccessToken(any(User.class))).thenReturn("access");
        when(refreshTokenService.issue(any(User.class))).thenReturn("refresh");

        AuthResponse response = authService.login(
                new AuthRequest("donor@lifelink.test", "Password123!"));

        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.refreshToken()).isEqualTo("refresh");
        verify(auditService).record(anyString(), anyString(), anyString(), any());
    }

    @Test
    void refreshRotatesTokenAndIssuesNewPair() {
        User user = donorUser(true);
        when(refreshTokenService.rotate("old-refresh"))
                .thenReturn(new RefreshTokenService.RotatedToken(user, "new-refresh"));
        when(jwtUtil.generateAccessToken(user)).thenReturn("new-access");

        AuthResponse response = authService.refresh("old-refresh");

        assertThat(response.accessToken()).isEqualTo("new-access");
        assertThat(response.refreshToken()).isEqualTo("new-refresh");
    }
}
