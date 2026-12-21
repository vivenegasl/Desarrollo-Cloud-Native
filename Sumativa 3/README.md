# Sumativa 3: Sistema Asíncrono con RabbitMQ, Roles RBAC (Azure AD B2C), Oracle Cloud y AWS S3
**Asignatura:** Desarrollo Cloud Native (CDY2204) - Duoc UC (Semana 8)

## 📋 Requisitos Implementados (100% Rúbrica)
1. **RabbitMQ en Docker (2 Colas):**
   - **Cola 1 (`tickets.queue`):** Recibe las operaciones de tickets emitidas por el productor en Java (`TicketQueueProducer`).
   - **Cola 2 (`tickets.error.queue`):** Dead Letter Queue (DLQ) donde se enrutan automáticamente los mensajes con errores o fallos simulados (`simulateError: true`).
   - **Endpoint Consumidor a Oracle (`POST /api/v1/queue/consume`):** Consume los mensajes pendientes de la Cola 1 y los guarda en una **tabla distinta** en Oracle Cloud (`TICKET_QUEUE_CONSUMED_S3`).
2. **Seguridad RBAC con 2 Roles (Azure AD B2C + Spring Security):**
   - **Rol 1 (`ROLE_DOWNLOAD`):** Exclusivo para endpoints de descarga (`/api/v1/tickets/*/download`, `/download/**`, `/*/presigned-url`). Bloqueado (`403`) en el resto de endpoints.
   - **Rol 2 (`ROLE_ADMIN`):** Autorizado en el resto de endpoints (`/api/v1/tickets/generate`, `PUT`, `DELETE`, `upload-s3`, `/events/**`, `/queue/**`).
3. **API Gateway + AWS S3 + Oracle Cloud Autonomous DB:**
   - OpenAPI 3.0 listo en `aws-api-gateway/api-gateway-openapi.json`.
   - Driver `ojdbc11-production` + scripts DDL en `oracle/schema_sumativa3.sql` + perfil `oracle`.
   - Subida automática de PDFs con QR a Amazon S3.

## 🚀 Ejecución Local / Docker Compose
```powershell
# Pruebas unitarias Maven (7/7 PASS):
& "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" -f "Sumativa 3\ticket-service\pom.xml" clean test

# Levantar RabbitMQ + Microservicio en Docker:
cd "Sumativa 3"
docker compose up -d --build
```
