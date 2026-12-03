FROM maven:3.9.11-eclipse-temurin-21 AS build

WORKDIR /workspace

COPY . .
RUN chmod +x mvnw && ./mvnw clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine-3.24

RUN apk update \
    && apk upgrade --no-cache \
    && apk add --no-cache wget \
    && addgroup -S banking \
    && adduser -S banking -G banking

WORKDIR /app
COPY --from=build --chown=banking:banking /workspace/target/banking-core-0.0.1-SNAPSHOT.jar app.jar

USER banking

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=3s --start-period=30s --retries=5 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
