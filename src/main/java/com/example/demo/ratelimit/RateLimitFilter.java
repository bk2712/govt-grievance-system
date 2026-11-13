package com.example.demo.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.BucketProxy;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/**
 * Token-bucket rate limiter in front of auth endpoints. Returns RFC 7807 ProblemDetail
 * with {@code Retry-After} header on 429.
 *
 * Buckets are keyed by client IP (safer than only email, since enumeration from one IP is the attack).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)   // after CorrelationIdFilter, before everything else
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(RateLimitFilter.class);

    // WHY: hitting /register or /login too often is the single most common brute-force vector.
    private static final Set<String> AUTH_PATHS = Set.of(
            "/api/v1/user/register",
            "/api/v1/user/login");

    private static final Set<String> OTP_PATHS = Set.of(
            "/api/v1/user/share-otp",
            "/api/v1/user/verify-otp",
            "/api/v1/user/set-new-password");

    private final RateLimitProvider provider;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(RateLimitProvider provider, ObjectMapper objectMapper) {
        this.provider = provider;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getServletPath();
        boolean auth = AUTH_PATHS.contains(path);
        boolean otp  = OTP_PATHS.contains(path);

        if (!auth && !otp) {
            filterChain.doFilter(request, response);
            return;
        }

        String ip = clientIp(request);
        String key = (auth ? "rl:auth:" : "rl:otp:") + ip;

        try {
            BucketProxy bucket = provider.proxyManager()
                    .getProxy(key.getBytes(StandardCharsets.UTF_8),
                            () -> auth ? provider.authBucket() : provider.otpBucket());
            ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
            if (probe.isConsumed()) {
                response.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
                filterChain.doFilter(request, response);
                return;
            }
            long waitSeconds = Duration.ofNanos(probe.getNanosToWaitForRefill()).toSeconds();
            writeTooManyRequests(request, response, waitSeconds);
        } catch (Exception ex) {
            // WHY: fail-OPEN (allow the request). A broken rate limiter must not DoS legitimate users.
            LOG.warn("Rate-limit check failed, allowing request through: {}", ex.getMessage());
            filterChain.doFilter(request, response);
        }
    }

    private static String clientIp(HttpServletRequest req) {
        String fwd = req.getHeader("X-Forwarded-For");
        if (fwd != null && !fwd.isBlank()) {
            return fwd.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    private void writeTooManyRequests(HttpServletRequest req, HttpServletResponse res, long retryAfterSec)
            throws IOException {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
                "Rate limit exceeded. Try again in " + retryAfterSec + " seconds.");
        pd.setTitle("Too many requests");
        pd.setInstance(URI.create(req.getRequestURI()));
        pd.setProperty("timestamp", Instant.now().toString());
        pd.setProperty("retryAfterSeconds", retryAfterSec);
        res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        res.setHeader("Retry-After", String.valueOf(retryAfterSec));
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(res.getWriter(), pd);
    }
}
