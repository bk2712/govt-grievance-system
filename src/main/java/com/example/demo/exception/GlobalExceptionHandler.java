package com.example.demo.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * RFC 7807 ProblemDetail-based error responses, plus a `traceId` field so each error
 * can be correlated against the logs (populated by CorrelationIdFilter via MDC).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String TRACE_HEADER = "traceId";

    // ---- 400 ---------------------------------------------------------
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> onValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> {
                    Map<String, String> m = new LinkedHashMap<>();
                    m.put("field", e.getField());
                    m.put("message", e.getDefaultMessage() == null ? "invalid" : e.getDefaultMessage());
                    return m;
                })
                .toList();
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Validation failed", "One or more fields are invalid", req);
        pd.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> onConstraintViolation(ConstraintViolationException ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Constraint violation", ex.getMessage(), req);
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler({BadRequestException.class, HttpMessageNotReadableException.class, IllegalArgumentException.class})
    public ResponseEntity<ProblemDetail> onBadRequest(Exception ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Bad request", ex.getMessage(), req);
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> onUploadTooBig(MaxUploadSizeExceededException ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.PAYLOAD_TOO_LARGE, "Upload too large",
                "Request exceeds the maximum allowed size", req);
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(pd);
    }

    // ---- 401 / 403 ---------------------------------------------------
    @ExceptionHandler({UnauthorizedException.class, AuthenticationException.class, BadCredentialsException.class})
    public ResponseEntity<ProblemDetail> onUnauthorized(Exception ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.UNAUTHORIZED, "Unauthorized", ex.getMessage(), req);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(pd);
    }

    @ExceptionHandler({ForbiddenException.class, AccessDeniedException.class})
    public ResponseEntity<ProblemDetail> onForbidden(Exception ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.FORBIDDEN, "Forbidden",
                ex.getMessage() == null ? "Access denied" : ex.getMessage(), req);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(pd);
    }

    // ---- 404 / 405 ---------------------------------------------------
    @ExceptionHandler({ResourceNotFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ProblemDetail> onNotFound(Exception ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.NOT_FOUND, "Not found", ex.getMessage(), req);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
    }

    // ---- 409 --------------------------------------------------------
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ProblemDetail> onConflict(ConflictException ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.CONFLICT, "Conflict", ex.getMessage(), req);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
    }

    // ---- 429 --------------------------------------------------------
    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> onRateLimit(RateLimitExceededException ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.TOO_MANY_REQUESTS, "Too many requests", ex.getMessage(), req);
        pd.setProperty("retryAfterSeconds", ex.getRetryAfterSeconds());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(ex.getRetryAfterSeconds()))
                .body(pd);
    }

    // ---- 503 -------------------------------------------------------
    @ExceptionHandler(AiServiceUnavailableException.class)
    public ResponseEntity<ProblemDetail> onAiDown(AiServiceUnavailableException ex, HttpServletRequest req) {
        ProblemDetail pd = problem(HttpStatus.SERVICE_UNAVAILABLE, "AI service unavailable", ex.getMessage(), req);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(pd);
    }

    // ---- 500 fallback -------------------------------------------------
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> onUnhandled(Exception ex, HttpServletRequest req) {
        LOG.error("Unhandled exception", ex);
        ProblemDetail pd = problem(HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal error",
                "An unexpected error occurred; see server logs with traceId=" + MDC.get(TRACE_HEADER), req);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(pd);
    }

    // ---- helpers ----------------------------------------------------
    private static ProblemDetail problem(HttpStatus status, String title, String detail, HttpServletRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail == null ? "" : detail);
        pd.setTitle(title);
        pd.setInstance(URI.create(req.getRequestURI()));
        pd.setProperty("timestamp", Instant.now().toString());
        String traceId = MDC.get(TRACE_HEADER);
        if (traceId != null) {
            pd.setProperty("traceId", traceId);
        }
        return pd;
    }
}
