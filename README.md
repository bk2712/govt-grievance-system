# Government Grievance System — Backend

Spring Boot 3.4 + Java 21 backend for the Government Grievance System.

## Highlights

- JWT auth with Redis-backed blacklist, OAuth2 (Google/GitHub via cookie handoff)
- Role-based access (`CITIZEN`, `OFFICER`, `ADMIN`) with `@PreAuthorize` + role-scoped routes
- 11-state grievance lifecycle with DB-enforced CHECK constraints
- Append-only audit trail (`grievance_status_history`)
- STOMP WebSocket real-time notifications
- Bucket4j + Redis rate limiting on auth endpoints
- Redis caching for hot reads (per-cache TTLs)
- AI classification via a Python microservice (Resilience4j circuit breaker on the client)
- RFC 7807 ProblemDetail errors + correlation ID in every log line
- Flyway migrations (6 versioned scripts) — Hibernate `ddl-auto=validate`
- OpenAPI 3 / Swagger UI
- Micrometer → Prometheus metrics, Logstash JSON logs in prod
- Testcontainers (Postgres + Redis) integration tests, JaCoCo coverage gate (60%)

## Local setup

1. Install **Java 21**, **PostgreSQL 16**, **Redis 7** (or [Memurai](https://www.memurai.com/) on Windows).
2. `createdb govt_grievance_system`.
3. Copy `.env.example` → `.env` and fill in secrets (DB password, JWT secret, Stripe keys, Cloudinary keys, Gmail app password, Google/GitHub OAuth client credentials, AI service URL+token).
4. Export the env vars (Git Bash: `set -a && source .env && set +a`; PowerShell: see `.env.example` for a one-liner).
5. `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`

The server comes up on `http://localhost:8080`. Flyway creates the schema and seeds the admin user + 10 reference departments.

## Default credentials

Admin (change this on first login):
```
Email:    admin@grievance.local
Password: Admin@12345
```

## Key URLs

| URL | Purpose |
|---|---|
| `http://localhost:8080/swagger-ui.html` | OpenAPI / Swagger UI (grouped by tag) |
| `http://localhost:8080/v3/api-docs` | OpenAPI JSON spec |
| `http://localhost:8080/actuator/health` | Health probe |
| `http://localhost:8080/actuator/prometheus` | Prometheus metrics |

## Tests

```bash
./mvnw test                    # unit + Testcontainers integration + coverage gate
./mvnw verify                  # also enforces JaCoCo min coverage (60%)
```

Integration tests spin up **real** Postgres and Redis via Testcontainers (requires Docker Desktop or similar).

## Package overview

```
com.example.demo
├── GovtGrievanceSystemApplication     Spring Boot entry
├── config/                             SecurityConfig, CloudinaryConfig, CorsConfig, OAuth2SuccessHandler, OpenApiConfig, RedisCacheConfig
│   └── properties/                     @ConfigurationProperties records (Jwt, Cloudinary, Stripe, AiService, Frontend, RateLimit, Cors)
├── controller/                         UserRegLog, Grievance, Officer, Admin, Analytics, Payment
├── service/                            RegisterLogin, Grievance (with lifecycle), Analytics, Jwt, SendEmail, Cloudinary, StripePayment, OrderReceipt, Template
├── dao/                                All JpaRepositories (JpaSpecificationExecutor where needed)
├── entity/                             JPA entities incl. new GrievanceStatusHistory, GrievanceRemark, Department
│   └── enums/                          Role, ApplicationStatus (with state machine), GrievancePriority, Sentiment, OtpType, PaymentMethod, TransactionStatus
├── dto/                                Request/response DTOs (records) grouped by domain
├── mapper/                             MapStruct DTO ↔ entity mappers
├── exception/                          Custom exceptions + GlobalExceptionHandler
├── filter/                             CorrelationIdFilter, JwtAuthenticationFilter
├── ratelimit/                          RateLimitProvider, RateLimitFilter
├── security/                           CustomAuthenticationEntryPoint, CustomAccessDeniedHandler
├── event/                              Spring events + GrievanceEventListener
├── websocket/                          WebSocketConfig, JwtChannelInterceptor
├── aiclient/                           AiClient (RestClient + @CircuitBreaker)
└── util/                               (reserved)
```

## Flyway migrations

| Version | Description |
|---|---|
| V1 | Baseline schema (users, user_applications, officer_profile, documents, transactions, otp_details, email_details) |
| V2 | Departments table + role column CHECK (CITIZEN/OFFICER/ADMIN) + legacy role value normalisation |
| V3 | Grievance lifecycle: `assigned_officer_id` FK, `resolved_at`, `closed_at`, `grievance_status_history`, `grievance_remark`, status CHECK |
| V4 | AI classification columns on grievances (nullable) |
| V5 | Hot-column indexes |
| V6 | Seed 10 departments + default admin user |

## Resume talking points for this service specifically

- Full JWT with Redis-backed blacklist (TTL = token lifetime, so Redis memory doesn't grow unbounded; fail-open on Redis outage keeps auth available)
- OAuth2 success handler fixed to use short-lived (60s) `HttpOnly`+`Secure`+`SameSite=Lax` cookie instead of the insecure "token in URL fragment" pattern
- CORS + rate limit + correlation ID filters composed in explicit order via `addFilterBefore`/`addFilterAfter` for determinism
- Grievance state machine encoded three ways for defense-in-depth: enum method `canTransitionTo`, service-layer check, DB CHECK constraint
- Resilience4j `@CircuitBreaker` + `@Retry` on the AI client — grievance submission succeeds even when the AI service is OPEN
- `@TransactionalEventListener(AFTER_COMMIT)` on WebSocket notifications so we never notify about a transaction that rolled back
- MapStruct @Mapper beans with `componentModel=spring` for compile-time-safe DTO mapping
- Testcontainers + `DynamicPropertySource` for real-DB integration tests
