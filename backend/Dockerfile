# ── Build stage ───────────────────────────────────────────────────────────────
FROM maven:3.9.8-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the complete backend and build it in one Maven invocation.
# Spring AI was removed; all remaining dependencies resolve from Maven Central.
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp -DskipTests package

# ── Runtime stage ─────────────────────────────────────────────────────────────
# eclipse-temurin:17-jre-alpine has no ARM64 image — use slim instead
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN groupadd -r ticketx && useradd -r -g ticketx ticketx
COPY --from=build /app/target/*.jar app.jar
RUN chown ticketx:ticketx app.jar

USER ticketx
EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:MaxRAMPercentage=75", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
