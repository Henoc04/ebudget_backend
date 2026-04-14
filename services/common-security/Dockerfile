# Build stage for common-security library
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app

# Copy maven wrapper and pom
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Make mvnw executable and download dependencies
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Copy source code
COPY src ./src

# Build and install the library
RUN mvn clean install -DskipTests

# The JAR will be available at /root/.m2/repository/com/expertise/ebudget/common-security/1.0.0/
