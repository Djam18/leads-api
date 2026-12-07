# Stage 1 — Reproducible Maven build (context is repository root so docs/03-api-design/openapi.yaml is packaged)
FROM eclipse-temurin:21.0.5_11-jdk-alpine AS builder
WORKDIR /workspace/backend

COPY backend/mvnw ./mvnw
COPY backend/.mvn ./.mvn
COPY backend/pom.xml ./pom.xml
RUN chmod +x ./mvnw && ./mvnw -B dependency:go-offline

COPY docs/03-api-design/openapi.yaml /workspace/docs/03-api-design/openapi.yaml
COPY backend/src ./src
RUN ./mvnw -B package -DskipTests

# Stage 2 — Minimal non-root JRE runtime
FROM eclipse-temurin:21.0.5_11-jre-alpine AS runtime
RUN addgroup -g 10001 -S appgroup && adduser -u 10001 -S appuser -G appgroup

WORKDIR /app
COPY --from=builder --chown=10001:10001 /workspace/backend/target/leads-api-*.jar /app/app.jar

USER 10001:10001
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=3s --start-period=20s --retries=6 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
