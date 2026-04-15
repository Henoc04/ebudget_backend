# ===========================================
# Build context: ./backend  (set in render.yaml)
# ===========================================

# Stage 1: Build
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /build

RUN apk add --no-cache maven

# Copy parent POM first (needed for Maven parent resolution)
COPY pom.xml ./pom.xml
COPY services/user-service/pom.xml ./services/user-service/pom.xml

# Pre-fetch dependencies (cached layer if POMs don't change)
RUN mvn install -N -q && \
    mvn dependency:go-offline -f services/user-service/pom.xml -B || true

# Copy source
COPY services/user-service/src ./services/user-service/src

# Build
RUN mvn clean package -DskipTests -f services/user-service/pom.xml

# ===========================================
# Stage 2: Production image
# ===========================================
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -g 1001 -S appgroup && adduser -u 1001 -S appuser -G appgroup

WORKDIR /app

COPY --from=build /build/services/user-service/target/*.jar app.jar

RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 8040

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:${PORT:-8040}/actuator/health || exit 1

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT:-8040} -jar app.jar"]
