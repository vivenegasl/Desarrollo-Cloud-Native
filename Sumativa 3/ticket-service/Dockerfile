# ==============================================================================
# Dockerfile Multi-Stage Build: TicketFlow Securitized Service
# Asignatura: Desarrollo Cloud Native (CDY2204) - Duoc UC (Sumativa 2)
# ==============================================================================

# Etapa 1: Compilación con Maven y OpenJDK 21
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder

WORKDIR /build

# Cache de dependencias de Maven
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copia de código fuente y compilación empaquetada
COPY src ./src
RUN mvn clean package -DskipTests -B

# Etapa 2: Imagen final de ejecución ligera (JRE 21 Alpine)
FROM eclipse-temurin:21-jre-alpine

LABEL maintainer="Víctor Lind <victor.lind@duocuc.cl>"
LABEL description="TicketFlow Securitized Microservice - Spring Security 6 & Azure AD (IDaaS)"
LABEL version="2.0.0"

# Instalar curl para healthcheck de Docker y utilidades
RUN apk add --no-cache curl tzdata \
    && cp /usr/share/zoneinfo/America/Santiago /etc/localtime \
    && echo "America/Santiago" > /etc/timezone

# Crear usuario y grupo no-root por seguridad
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Crear directorios para almacenamiento de tickets
RUN mkdir -p /app/storage/tickets /mnt/efs/tickets \
    && chown -R appuser:appgroup /app /mnt/efs/tickets

# Copiar el archivo JAR generado desde la etapa de compilación
COPY --from=builder /build/target/ticket-service-*.jar /app/app.jar
RUN chown appuser:appgroup /app/app.jar

# Variables de entorno por defecto
ENV SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=8080 \
    JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=20s --timeout=5s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
