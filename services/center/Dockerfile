# ===========================================
# Stage 1: Build common-security library
# ===========================================
FROM eclipse-temurin:21-jdk-alpine AS common-build
WORKDIR /build

# Install Maven
RUN apk add --no-cache maven

# Copy common-security source
COPY common-security/pom.xml ./common-security/pom.xml
COPY common-security/src ./common-security/src

# Build and install common-security to local Maven repo
WORKDIR /build/common-security
RUN mvn clean install -DskipTests

# ===========================================
# Stage 2: Build center-service
# ===========================================
FROM eclipse-temurin:21-jdk-alpine AS service-build
WORKDIR /build

# Install Maven
RUN apk add --no-cache maven

# Copy Maven repository from common-build stage (contains common-security)
COPY --from=common-build /root/.m2/repository /root/.m2/repository

# Copy center service source
COPY center/pom.xml ./pom.xml
COPY center/src ./src

# Build the application (single step - more reliable)
RUN mvn clean package -DskipTests "-Dmaven.test.skip=true"

# ===========================================
# Stage 3: Production image
# ===========================================
FROM eclipse-temurin:21-jre-alpine

# Add non-root user for security
RUN addgroup -g 1001 -S appgroup && adduser -u 1001 -S appuser -G appgroup

WORKDIR /app

# Copy the built jar
COPY --from=service-build /build/target/*.jar app.jar

# Change ownership
RUN chown -R appuser:appgroup /app

# Switch to non-root user
USER appuser

# Expose port
EXPOSE 8050

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8050/actuator/health || exit 1

# JVM options for containers
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
