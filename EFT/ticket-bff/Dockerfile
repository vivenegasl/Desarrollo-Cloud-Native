FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
LABEL maintainer="Victor Lind <victor.lind@duocuc.cl>"
LABEL description="TicketFlow BFF Orchestrator - Spring Boot 3, RabbitMQ, Azure AD B2C"

RUN apk add --no-cache curl tzdata \
    && cp /usr/share/zoneinfo/America/Santiago /etc/localtime \
    && echo "America/Santiago" > /etc/timezone

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app
COPY --from=builder /build/target/ticket-bff-*.jar /app/app.jar
RUN chown appuser:appgroup /app/app.jar

ENV SERVER_PORT=8081 \
    JAVA_OPTS="-Xms128m -Xmx256m -XX:+UseContainerSupport"

USER appuser
EXPOSE 8081

HEALTHCHECK --interval=20s --timeout=5s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8081/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
