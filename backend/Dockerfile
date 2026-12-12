# Two stages: build the jar with the full JDK, then run it on a smaller JRE image.
# Used by Vercel (container runtime) and, later, docker-compose.

# ---------- 1. Build ----------
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Copy only the build files first, so the dependency download is cached
# and re-used until pom.xml changes.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
# Tests already run in development; skip them here to keep deploys fast.
RUN ./mvnw -B -q package -DskipTests

# ---------- 2. Run ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

# Don't run as root inside the container.
RUN useradd --system --no-create-home app
COPY --from=build /app/target/notes-api.jar app.jar
USER app

# Spring Boot reads PORT (server.port=${PORT:8080}).
ENV PORT=8080
EXPOSE 8080

# Size the JVM heap from the container's memory limit, not the host's.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
