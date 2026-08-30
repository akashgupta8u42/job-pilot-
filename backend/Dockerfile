# ==============================================================================
# Stage 1: Build executable Spring Boot JAR with Maven
# ==============================================================================
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

# Pre-fetch project dependencies for layer caching
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy application source tree and package application
COPY src ./src
RUN mvn clean package -DskipTests -B

# ==============================================================================
# Stage 2: Production lightweight runtime
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime

# Install curl for container healthcheck
RUN apk add --no-cache curl

# Create dedicated non-root application user and group
RUN addgroup -S jobpilot && adduser -S jobpilot -G jobpilot

WORKDIR /app

# Create upload directory and assign permissions
RUN mkdir -p /app/uploads && chown -R jobpilot:jobpilot /app

# Copy packaged JAR artifact from builder stage
COPY --from=builder --chown=jobpilot:jobpilot /build/target/jobpilot-backend-0.0.1-SNAPSHOT.jar app.jar

# Run as non-root user for security hardening
USER jobpilot

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=docker \
    JOBPILOT_STORAGE_UPLOAD_DIR=/app/uploads \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
