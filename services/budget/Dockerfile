# ===========================================
# Build context: ./backend  (set in render.yaml)
# ===========================================

# Stage 1: Build common-security library
FROM eclipse-temurin:21-jdk-alpine AS common-build
WORKDIR /build

RUN apk add --no-cache maven

# Copy parent POM + common-security POMs (cached layer)
COPY pom.xml ./pom.xml
COPY services/common-security/pom.xml ./services/common-security/pom.xml

# Install parent POM and pre-fetch common-security dependencies
RUN mvn install -N -q && \
    mvn dependency:go-offline -f services/common-security/pom.xml -B || true

# Copy common-security source and build
COPY services/common-security/src ./services/common-security/src
RUN mvn clean install -DskipTests -f services/common-security/pom.xml

# ===========================================
# Stage 2: Build budget-service
# ===========================================
FROM eclipse-temurin:21-jdk-alpine AS service-build
WORKDIR /build

RUN apk add --no-cache maven

# Reuse Maven repository (contains parent pom + common-security artifacts)
COPY --from=common-build /root/.m2/repository /root/.m2/repository

# Copy parent POM + budget POM (cached layer)
COPY pom.xml ./pom.xml
COPY services/budget/pom.xml ./services/budget/pom.xml

# Pre-fetch budget-service dependencies
RUN mvn dependency:go-offline -f services/budget/pom.xml -B || true

# Copy source and build
COPY services/budget/src ./services/budget/src
RUN mvn clean package -DskipTests -f services/budget/pom.xml

# ===========================================
# Stage 3: Production image
# ===========================================
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -g 1001 -S appgroup && adduser -u 1001 -S appuser -G appgroup

WORKDIR /app

COPY --from=service-build /build/services/budget/target/*.jar app.jar

RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 8060

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:${PORT:-8060}/actuator/health || exit 1

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"

# DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD are injected by Render via render.yaml
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS \
  -Dserver.port=${PORT:-8060} \
  -Dspring.datasource.url=jdbc:postgresql://${DB_HOST:-localhost}:${DB_PORT:-5432}/${DB_NAME:-budget} \
  -Dspring.datasource.username=${DB_USER:-postgres} \
  -Dspring.datasource.password=${DB_PASSWORD:-postgres} \
  -jar app.jar"]
