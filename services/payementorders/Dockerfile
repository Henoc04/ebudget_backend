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
# Stage 2: Build paymentorders-service
# ===========================================
FROM eclipse-temurin:21-jdk-alpine AS service-build
WORKDIR /build

RUN apk add --no-cache maven

# Reuse Maven repository (contains parent pom + common-security artifacts)
COPY --from=common-build /root/.m2/repository /root/.m2/repository

# Copy parent POM + service POM (cached layer)
COPY pom.xml ./pom.xml
COPY services/payementorders/pom.xml ./services/payementorders/pom.xml

# Pre-fetch service dependencies
RUN mvn dependency:go-offline -f services/payementorders/pom.xml -B || true

# Copy source and build
COPY services/payementorders/src ./services/payementorders/src
RUN mvn clean package -DskipTests -f services/payementorders/pom.xml

# ===========================================
# Stage 3: Production image
# ===========================================
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -g 1001 -S appgroup && adduser -u 1001 -S appuser -G appgroup

WORKDIR /app

COPY --from=service-build /build/services/payementorders/target/*.jar app.jar

# Create uploads directory for file attachments
RUN mkdir -p /app/uploads && chown -R appuser:appgroup /app

USER appuser

EXPOSE 8070

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:${PORT:-8070}/actuator/health || exit 1

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"

# DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD are injected by Render via render.yaml
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS \
  -Dserver.port=${PORT:-8070} \
  -Dspring.datasource.url=jdbc:postgresql://${DB_HOST:-localhost}:${DB_PORT:-5432}/${DB_NAME:-payment} \
  -Dspring.datasource.username=${DB_USER:-postgres} \
  -Dspring.datasource.password=${DB_PASSWORD:-postgres} \
  -jar app.jar"]
