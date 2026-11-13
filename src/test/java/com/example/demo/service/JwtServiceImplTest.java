package com.example.demo.service;

import com.example.demo.config.properties.JwtProperties;
import com.example.demo.entity.Users;
import com.example.demo.entity.enums.Role;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Pure-unit tests for JwtServiceImpl — Redis mocked, no Spring context. */
class JwtServiceImplTest {

    // base64url of "test-secret-key-at-least-32-bytes-long-xxxxxxxx"
    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWF0LWxlYXN0LTMyLWJ5dGVzLWxvbmc";

    private StringRedisTemplate redis;
    private JwtServiceImpl jwt;

    @BeforeEach
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        when(redis.hasKey(anyString())).thenReturn(false);
        jwt = new JwtServiceImpl(new JwtProperties(SECRET, 3_600_000L, "govt-grievance-system"), redis);
    }

    @Test
    void generateAndParseRoundTrip() {
        Users u = new Users();
        u.setId(UUID.randomUUID());
        u.setEmail("a@b.com");
        u.setRole(Role.CITIZEN);
        u.setFirstname("Alice");
        u.setLastname("Smith");

        String token = jwt.generateToken(u);

        assertThat(token).isNotBlank();
        assertThat(jwt.extractParticularClaim(token, Claims::getSubject)).isEqualTo("a@b.com");
        String roleClaim = jwt.extractParticularClaim(token, c -> c.get("role", String.class));
        String userIdClaim = jwt.extractParticularClaim(token, c -> c.get("userId", String.class));
        assertThat(roleClaim).isEqualTo("CITIZEN");
        assertThat(userIdClaim).isEqualTo(u.getId().toString());
    }

    @Test
    void expiredTokenRejected() {
        Users u = new Users();
        u.setId(UUID.randomUUID());
        u.setEmail("x@y.com");
        u.setRole(Role.CITIZEN);
        JwtServiceImpl shortJwt = new JwtServiceImpl(
                new JwtProperties(SECRET, 1L /* already expired on arrival */, "govt-grievance-system"), redis);
        String token = shortJwt.generateToken(u);
        try { Thread.sleep(5); } catch (InterruptedException ignored) {}
        assertThat(shortJwt.tokenExpired(token)).isTrue();
    }

    @Test
    void blacklistCheckUsesRedis() {
        when(redis.hasKey(anyString())).thenReturn(true);
        assertThat(jwt.isTokenBlacklisted("abc")).isTrue();
        verify(redis).hasKey(anyString());
    }
}
