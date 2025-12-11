# Multi-stage build for Noxxy application

# Stage 1: Build
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

# Copy pom.xml and download dependencies (for better caching)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Runtime
FROM eclipse-temurin:17-jre

WORKDIR /app

# Copy the JAR from build stage
COPY --from=build /app/target/noxxy-*.jar app.jar

# Expose port
EXPOSE 8080

# Set default environment variables (can be overridden)
ENV MONGODB_URI=mongodb://mongodb:27017/noxxy
ENV JWT_SECRET=noxxy-default-secret-change-in-production
ENV JWT_EXPIRATION_MS=86400000
ENV SERVER_PORT=8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
