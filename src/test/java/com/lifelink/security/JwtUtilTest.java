package com.lifelink.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lifelink.config.AppProperties;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.support.TestProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtUtilTest {

    private final JwtUtil jwtUtil = new JwtUtil(TestProperties.defaults());

    private User user() {
        return User.builder().id(7L).email("donor@lifelink.test")
                .password("x").role(Role.DONOR).build();
    }

    @Test
    void generatedTokenCarriesSubjectRoleAndType() {
        Claims claims = jwtUtil.parse(jwtUtil.generateAccessToken(user()));

        assertThat(claims.getSubject()).isEqualTo("donor@lifelink.test");
        assertThat(claims.get("role", String.class)).isEqualTo("DONOR");
        assertThat(claims.get("uid", Long.class)).isEqualTo(7L);
        assertThat(jwtUtil.isAccessToken(claims)).isTrue();
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtUtil.generateAccessToken(user());
        String tampered = token.substring(0, token.length() - 3) + "abc";

        assertThatThrownBy(() -> jwtUtil.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFromDifferentKeyIsRejected() {
        AppProperties other = new AppProperties(
                new AppProperties.Jwt(
                        "YW5vdGhlci1zZWNyZXQta2V5LWZvci10ZXN0aW5nLW9ubHktMjU2LWJpdHMtbG9uZy0hIQ==",
                        900_000, 7),
                TestProperties.defaults().cors(),
                TestProperties.defaults().rateLimit(),
                TestProperties.defaults().notifications(),
                TestProperties.defaults().matching(),
                TestProperties.defaults().donor());
        String foreignToken = new JwtUtil(other).generateAccessToken(user());

        assertThatThrownBy(() -> jwtUtil.parse(foreignToken)).isInstanceOf(JwtException.class);
    }

    @Test
    void shortSecretFailsFast() {
        AppProperties weak = new AppProperties(
                new AppProperties.Jwt("c2hvcnQ=", 900_000, 7),
                TestProperties.defaults().cors(),
                TestProperties.defaults().rateLimit(),
                TestProperties.defaults().notifications(),
                TestProperties.defaults().matching(),
                TestProperties.defaults().donor());

        assertThatThrownBy(() -> new JwtUtil(weak))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("256 bits");
    }
}
