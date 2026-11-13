package com.example.demo.exception;

/**
 * Thrown by {@code RateLimitFilter} when a client exceeds its bucket.
 * Carries the number of seconds the client should wait before retrying
 * (surfaced as the {@code Retry-After} header on the 429 response).
 */
public class RateLimitExceededException extends RuntimeException {

    private final long retryAfterSeconds;

    public RateLimitExceededException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
