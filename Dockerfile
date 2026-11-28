# Multi-stage build for the Spring Boot backend.
#
# Stage 1 (builder): Maven + JDK 21 to produce the jar.
# Stage 2 (runtime): slim JRE 21 that only carries the jar + CA certs.
#
# ~140 MB final image. Cold-start on Render free tier is ~45 s.

# ---------- builder ----------
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /build

# Cache Maven dependencies first for faster rebuilds.
COPY .mvn ./.mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline

COPY src ./src
RUN ./mvnw -q -DskipTests -Dmaven.test.skip=true package && \
    cp target/*.jar /build/app.jar

# ---------- runtime ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Non-root user for reduced attack surface.
RUN addgroup -S spring && adduser -S spring -G spring
USER spring

COPY --from=builder /build/app.jar /app/app.jar

# Render routes external traffic to its own $PORT (default 10000 for web services).
# Spring reads --server.port off the command line so the runtime PORT wins over any
# baked-in SERVER_PORT. Fallback 8080 for local Docker runs.
EXPOSE 8080
EXPOSE 10000

# WHY: ExitOnOutOfMemoryError makes Render restart on OOM instead of thrashing.
ENTRYPOINT ["sh", "-c", "java $JAVA_TOOL_OPTIONS -XX:+ExitOnOutOfMemoryError -jar /app/app.jar --server.port=${PORT:-8080}"]
