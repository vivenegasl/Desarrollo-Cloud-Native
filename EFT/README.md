# Evaluación Final Transversal (EFT): Plataforma Cloud Native de Venta de Entradas
**Asignatura:** Desarrollo Cloud Native (CDY2204) - Duoc UC (Semana 9)

## 📋 Arquitectura del Sistema (100% Rúbrica EFT)
1. **Frontend Web SPA (`EFT/frontend/`, Puerto 80):**
   - Autenticación con **Azure AD B2C (MSAL.js PKCE)** y soporte de pruebas con roles.
   - Muestra catálogo de eventos (nombre, fecha, precio), permite agregar eventos (`ROLE_ADMIN`), seleccionar cantidad de entradas y visualizar el **resumen en vivo** (evento, cantidad, precio unitario y total).
2. **Microservicio BFF (`EFT/ticket-bff/`, Puerto 8081):**
   - Orquestador entre el Frontend, RabbitMQ y el Backend Core.
   - **Endpoint 1 (Producir):** `POST /api/bff/queues/produce`
   - **Endpoint 2 (Consumir):** `POST /api/bff/queues/consume`
   - Cálculo de resumen: `GET /api/bff/events/{eventCode}/summary?quantity=N`
3. **Microservicio Backend Core (`EFT/ticket-service/`, Puerto 8080):**
   - Persistencia en **Oracle Cloud Autonomous Database** (`oracle/schema_eft.sql`: `EFT_EVENTS`, `EFT_PURCHASE_ORDERS`, `EFT_TICKETS`, `EFT_QUEUE_AUDIT`).
   - Generación de tickets PDF con código QR y almacenamiento en **Amazon S3**.
   - Seguridad **Spring Security OAuth2 Resource Server** integrada con **Azure AD B2C** y roles (`ROLE_ADMIN`, `ROLE_USER`).
4. **RabbitMQ en Docker (`rabbitmq:3-management-alpine`):**
   - Cola principal `eft.orders.queue` y cola de errores DLQ `eft.orders.error.queue`.
5. **AWS API Gateway & CI/CD GitHub Actions:**
   - OpenAPI 3.0 en `aws-api-gateway/api-gateway-openapi.json` registrando `/api/bff/{proxy+}` y `/api/v1/{proxy+}`.
   - Pipeline completo en `.github/workflows/eft-ci-cd.yml`.

## 🚀 Ejecución y Pruebas
```powershell
# Pruebas unitarias Backend y BFF:
& "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" -f "EFT\ticket-service\pom.xml" clean test
& "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" -f "EFT\ticket-bff\pom.xml" clean test

# Levantar Stack Completo (RabbitMQ + Backend + BFF + Frontend):
cd "EFT"
docker compose up -d --build
```
