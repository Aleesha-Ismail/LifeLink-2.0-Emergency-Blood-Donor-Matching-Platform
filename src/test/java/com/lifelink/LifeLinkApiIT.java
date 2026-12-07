package com.lifelink;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.UserRepository;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Full-stack integration test against a real PostgreSQL container: Flyway
 * migration, Hibernate schema validation, security and the match lifecycle.
 *
 * <p>Runs with {@code mvn verify} when Docker is available (CI); skipped
 * otherwise.</p>
 */
@Tag("integration")
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LifeLinkApiIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired private TestRestTemplate rest;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private HttpHeaders headers(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }

    private JsonNode post(String path, Object body, String token, int expectedStatus) throws Exception {
        ResponseEntity<String> response = rest.exchange(path, HttpMethod.POST,
                new HttpEntity<>(body == null ? null : objectMapper.writeValueAsString(body),
                        headers(token)), String.class);
        assertThat(response.getStatusCode().value())
                .as(path + " -> " + response.getBody())
                .isEqualTo(expectedStatus);
        return response.getBody() == null || response.getBody().isBlank()
                ? null : objectMapper.readTree(response.getBody());
    }

    private JsonNode get(String path, String token, int expectedStatus) throws Exception {
        ResponseEntity<String> response = rest.exchange(path, HttpMethod.GET,
                new HttpEntity<>(headers(token)), String.class);
        assertThat(response.getStatusCode().value())
                .as(path + " -> " + response.getBody())
                .isEqualTo(expectedStatus);
        return response.getBody() == null || response.getBody().isBlank()
                ? null : objectMapper.readTree(response.getBody());
    }

    @Test
    void fullDonorToFulfilmentJourney() throws Exception {
        // 1. Register a donor (default role) and create a donor profile.
        JsonNode registered = post("/api/auth/register",
                Map.of("email", "it-donor@lifelink.test", "password", "Password123!",
                        "fullName", "IT Donor"), null, 201);
        String donorToken = registered.get("accessToken").asText();

        post("/api/donors", Map.of("bloodType", "O_NEGATIVE", "latitude", 24.8607,
                "longitude", 67.0011, "available", true), donorToken, 200);

        // 2. Refresh the token pair (rotation).
        JsonNode refreshed = post("/api/auth/refresh",
                Map.of("refreshToken", registered.get("refreshToken").asText()), null, 200);
        assertThat(refreshed.get("accessToken").asText()).isNotBlank();

        // 3. Create a hospital user directly (registration only creates DONORs).
        userRepository.save(User.builder()
                .email("it-hospital@lifelink.test")
                .fullName("IT Hospital")
                .password(passwordEncoder.encode("Password123!"))
                .role(Role.HOSPITAL)
                .build());
        JsonNode hospitalLogin = post("/api/auth/login",
                Map.of("email", "it-hospital@lifelink.test", "password", "Password123!"), null, 200);
        String hospitalToken = hospitalLogin.get("accessToken").asText();

        // 4. Hospital creates a request.
        JsonNode request = post("/api/requests", Map.of("bloodType", "O_POSITIVE",
                "quantity", 1, "urgency", "CRITICAL",
                "latitude", 24.8607, "longitude", 67.0011), hospitalToken, 201);
        long requestId = request.get("id").asLong();

        // 5. Matching finds the compatible O- donor, ranked by distance.
        JsonNode candidates = get("/api/matches/requests/" + requestId + "/candidates?radiusKm=50",
                hospitalToken, 200);
        assertThat(candidates.isArray()).isTrue();
        assertThat(candidates.size()).isGreaterThanOrEqualTo(1);
        long donorId = candidates.get(0).get("donorId").asLong();

        // 6. Hospital proposes, donor accepts, hospital completes.
        JsonNode match = post("/api/matches",
                Map.of("requestId", requestId, "donorId", donorId), hospitalToken, 201);
        long matchId = match.get("id").asLong();

        JsonNode accepted = post("/api/matches/" + matchId + "/accept", null, donorToken, 200);
        assertThat(accepted.get("status").asText()).isEqualTo("ACCEPTED");

        JsonNode completed = post("/api/matches/" + matchId + "/complete", null, hospitalToken, 200);
        assertThat(completed.get("status").asText()).isEqualTo("COMPLETED");

        // 7. The single-unit request is now fulfilled.
        JsonNode fulfilled = get("/api/requests?status=FULFILLED", hospitalToken, 200);
        assertThat(fulfilled.get("content").toString()).contains("\"id\":" + requestId);
    }

    @Test
    void anonymousRequestsAreRejectedWithProblemDetail() throws Exception {
        ResponseEntity<String> response = rest.getForEntity("/api/requests", String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).contains("\"status\":401");
    }
}
