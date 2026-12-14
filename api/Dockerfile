FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY api/.mvn api/.mvn
COPY api/mvnw api/pom.xml api/
COPY docs/05-ux-api/openapi.yaml docs/05-ux-api/openapi.yaml
COPY api/src api/src
WORKDIR /workspace/api
RUN ./mvnw -B -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/api/target/api-*.jar app.jar
USER 10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
