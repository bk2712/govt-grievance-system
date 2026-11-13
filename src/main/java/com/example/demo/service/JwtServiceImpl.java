package com.example.demo.service;

import com.example.demo.config.properties.JwtProperties;
import com.example.demo.entity.Users;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Objects;
import java.util.function.Function;

/**
 * JWT signing + validation + blacklist (Redis-backed so revocations survive restarts).
 * Replaces the former in-memory {@code ConcurrentHashMap} blacklist which leaked memory
 * indefinitely and lost state on every restart.
 */
@Service
public class JwtServiceImpl {

    // WHY: Keyed per-token on Redis with the token's own TTL — set expires memory automatically.
    private static final String BLACKLIST_PREFIX = "jwt:blacklist:";

    private static final Logger LOG = LoggerFactory.getLogger(JwtServiceImpl.class);

    private final JwtProperties jwtProperties;
    private final StringRedisTemplate redis;
    private final SecretKey signingKey;

    public JwtServiceImpl(JwtProperties jwtProperties, StringRedisTemplate redis) {
        this.jwtProperties = jwtProperties;
        this.redis = redis;
        this.signingKey = Keys.hmacShaKeyFor(resolveKeyBytes(jwtProperties.secret()));
    }

    /**
     * Accepts the JWT secret in any reasonable form:
     *   1. URL-safe Base64 (preferred; openssl rand -base64 48 | tr '+/' '-_')
     *   2. Standard Base64
     *   3. Raw UTF-8 bytes (any string of 32+ chars works)
     * The HMAC-SHA256 algorithm requires at least 32 bytes (256 bits).
     */
    private static byte[] resolveKeyBytes(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET is required and must not be blank.");
        }
        // Try URL-safe base64, then standard base64, then raw UTF-8 — whichever yields enough bytes.
        byte[] decoded = tryDecode(secret, true);
        if (decoded == null || decoded.length < 32) {
            decoded = tryDecode(secret, false);
        }
        if (decoded == null || decoded.length < 32) {
            decoded = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (decoded.length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET must decode to at least 32 bytes (256 bits). " +
                    "Generate one with: openssl rand -base64 48");
        }
        return decoded;
    }

    private static byte[] tryDecode(String s, boolean urlSafe) {
        try {
            return urlSafe ? Decoders.BASE64URL.decode(s) : Decoders.BASE64.decode(s);
        } catch (Exception ignored) {
            return null;
        }
    }

    public String generateToken(Users user) {
        long now = System.currentTimeMillis();
        String fullName = (safe(user.getFirstname()) + " " + safe(user.getLastname())).trim();
        return Jwts.builder()
                .issuer(jwtProperties.issuer())
                .subject(user.getEmail())
                .claim("role",   user.getRole() == null ? null : user.getRole().name())
                .claim("name",   fullName)
                .claim("userId", user.getId() == null ? null : user.getId().toString())
                .issuedAt(new Date(now))
                .expiration(new Date(now + jwtProperties.expirationMs()))
                .signWith(signingKey)
                .compact();
    }

    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public <T> T extractParticularClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(extractAllClaims(token));
    }

    public boolean isValid(String token, UserDetails user) {
        try {
            Claims claims = extractAllClaims(token);
            String subject = claims.getSubject();
            return Objects.equals(subject, user.getUsername())
                    && !claims.getExpiration().before(new Date())
                    && !isTokenBlacklisted(token);
        } catch (JwtException | IllegalArgumentException ex) {
            LOG.debug("JWT validation failed: {}", ex.getMessage());
            return false;
        }
    }

    public boolean tokenExpired(String token) {
        try {
            return extractAllClaims(token).getExpiration().before(new Date());
        } catch (JwtException ex) {
            return true;
        }
    }

    /** Blacklist a token so subsequent requests with it are rejected. TTL = remaining lifetime. */
    public void logoutUser(String token) {
        try {
            Date expiration = extractAllClaims(token).getExpiration();
            long remainingMs = Math.max(0, expiration.getTime() - System.currentTimeMillis());
            if (remainingMs > 0) {
                redis.opsForValue().set(BLACKLIST_PREFIX + token, "1", Duration.ofMillis(remainingMs));
            }
        } catch (JwtException ex) {
            LOG.debug("Attempted to blacklist invalid token: {}", ex.getMessage());
        } catch (Exception ex) {
            // WHY: Fail-open rather than fail-closed — if Redis is down we still accept logout
            // locally; the client will discard its token so most attacks are mitigated anyway.
            LOG.warn("Redis unavailable for JWT blacklist: {}", ex.getMessage());
        }
    }

    public boolean isTokenBlacklisted(String token) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(BLACKLIST_PREFIX + token));
        } catch (Exception ex) {
            LOG.warn("Redis unavailable for blacklist check: {}", ex.getMessage());
            return false;   // fail-open
        }
    }

    private static String safe(String s) { return s == null ? "" : s; }
}
