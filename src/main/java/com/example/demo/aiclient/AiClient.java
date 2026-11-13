package com.example.demo.aiclient;

import com.example.demo.config.properties.AiServiceProperties;
import com.example.demo.dto.ai.AiAnalyzeRequest;
import com.example.demo.dto.ai.AiAnalyzeResponse;
import com.example.demo.exception.AiServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Optional;

/**
 * Spring {@link RestClient}-backed client for the Python AI microservice.
 *
 * Wrapped in Resilience4j circuit breaker + retry so a flaky AI service never breaks
 * the grievance submission path. On fallback the backend saves the grievance with
 * {@code aiSuggested* == null} and the officer can still triage manually.
 */
@Component
public class AiClient {

    private static final Logger LOG = LoggerFactory.getLogger(AiClient.class);
    private static final String CB_NAME = "aiService";

    private final AiServiceProperties props;
    private final RestClient restClient;

    public AiClient(AiServiceProperties props) {
        this.props = props;
        // WHY: SimpleClientHttpRequestFactory wraps HttpURLConnection, which has a known bug —
        // on keep-alive connection reuse it sometimes reports the response Content-Type as
        // application/octet-stream even when the server actually sent application/json. That
        // broke every second AI call. JdkClientHttpRequestFactory uses java.net.http.HttpClient
        // (JDK 11+) which parses response headers correctly on reused connections.
        java.net.http.HttpClient httpClient = java.net.http.HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(props.timeoutMs()))
                // WHY: JDK HttpClient defaults to HTTP/2 with ALPN negotiation. uvicorn
                // (the AI service) only speaks HTTP/1.1, and the HTTP/2 preface sent on
                // what uvicorn treats as a 1.1 socket shows up as "Invalid HTTP request".
                .version(java.net.http.HttpClient.Version.HTTP_1_1)
                .build();
        org.springframework.http.client.JdkClientHttpRequestFactory requestFactory =
                new org.springframework.http.client.JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(props.timeoutMs()));

        // WHY: do NOT set a default Content-Type here. The Jackson message converter sets
        // Content-Type: application/json automatically when .body(request) is called, and
        // JdkClientHttpRequestFactory rejects duplicate Content-Type headers with 400.
        this.restClient = RestClient.builder()
                .baseUrl(props.baseUrl())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("X-AI-Service-Token", props.apiToken())
                .requestFactory(requestFactory)
                .build();
    }

    @Retry(name = CB_NAME)
    @CircuitBreaker(name = CB_NAME, fallbackMethod = "analyzeFallback")
    public Optional<AiAnalyzeResponse> analyze(AiAnalyzeRequest request) {
        if (!props.enabled()) {
            LOG.debug("AI service disabled by config — skipping analyze call");
            return Optional.empty();
        }
        LOG.info("Calling AI service /api/v1/analyze for grievance={}", request.grievanceId());
        try {
            AiAnalyzeResponse response = restClient.post()
                    .uri("/api/v1/analyze")
                    .body(request)
                    .retrieve()
                    .body(AiAnalyzeResponse.class);
            return Optional.ofNullable(response);
        } catch (ResourceAccessException ex) {
            // WHY: declared retry-exception; rethrow so Resilience4j can retry.
            throw ex;
        }
    }

    /** Resilience4j fallback — called on OPEN circuit, timeout, or exhausted retries. */
    @SuppressWarnings("unused")
    private Optional<AiAnalyzeResponse> analyzeFallback(AiAnalyzeRequest request, Throwable t) {
        LOG.warn("AI service unavailable, falling back for grievance={}: {}", request.grievanceId(), t.getMessage());
        // Return empty rather than throwing — grievance submission must not fail just because AI is down.
        if (t instanceof AiServiceUnavailableException) {
            throw (AiServiceUnavailableException) t;
        }
        return Optional.empty();
    }
}
