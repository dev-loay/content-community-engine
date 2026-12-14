# syntax=docker/dockerfile:1
FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY src/main/ src/main/
COPY docker/application.yaml src/main/resources/application.yaml
RUN --mount=type=cache,target=/root/.m2 \
    mvn --batch-mode --no-transfer-progress -Dmaven.test.skip=true package \
    && mv target/*.jar application.jar

FROM eclipse-temurin:21-jre
WORKDIR /app

ENV SPRING_DOCKER_COMPOSE_ENABLED=false
COPY --from=build --chown=10001:10001 /workspace/application.jar application.jar

USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "application.jar"]
