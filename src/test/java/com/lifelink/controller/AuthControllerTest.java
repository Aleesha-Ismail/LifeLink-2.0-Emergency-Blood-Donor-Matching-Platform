package com.lifelink.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelink.config.SecurityConfig;
import com.lifelink.dto.AuthRequest;
import com.lifelink.dto.AuthResponse;
import com.lifelink.model.Role;
import com.lifelink.security.JwtAuthFilter;
import com.lifelink.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Controller slice test for {@link AuthController}.
 *
 * <p>Security filters are disabled so the test focuses purely on the
 * controller's request/response mapping. The security configuration and its
 * collaborators are mocked so the web context still starts.</p>
 */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtAuthFilter jwtAuthFilter;

    @Test
    void loginReturnsTokenAndRole() throws Exception {
        AuthResponse response = AuthResponse.builder()
                .token("jwt-token")
                .email("donor@lifelink.test")
                .role(Role.DONOR)
                .build();
        when(authService.login(any(AuthRequest.class))).thenReturn(response);

        AuthRequest request = AuthRequest.builder()
                .email("donor@lifelink.test")
                .password("secret")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.email").value("donor@lifelink.test"))
                .andExpect(jsonPath("$.role").value("DONOR"));
    }

    @Test
    void registerReturnsTokenForNewDonor() throws Exception {
        AuthResponse response = AuthResponse.builder()
                .token("new-token")
                .email("new@lifelink.test")
                .role(Role.DONOR)
                .build();
        when(authService.register(any(AuthRequest.class))).thenReturn(response);

        AuthRequest request = AuthRequest.builder()
                .email("new@lifelink.test")
                .password("secret")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("new-token"))
                .andExpect(jsonPath("$.role").value("DONOR"));
    }
}