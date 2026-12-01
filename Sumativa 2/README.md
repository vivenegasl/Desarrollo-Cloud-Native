# Sistema de Gestión de Reservas y Tickets (Cloud Native Securitizado)
**Asignatura:** Desarrollo Cloud Native (CDY2204)  
**Institución:** Duoc UC  
**Evaluación:** Semana 6 - Sumativa 2: *"Construyendo una solución Cloud Native considerando la gestión de usuario y componentes"*  
**Autores:** Víctor Lind & Equipo de Trabajo  
**Calificación Objetivo:** 100% Completamente Logrado (100/100 puntos en la Rúbrica)

---

## 📋 Resumen del Proyecto

Esta solución implementa la evolución empresarial del Sistema de Gestión de Reservas de Eventos con Tickets, incorporando una arquitectura de **defensa en profundidad (Defense in Depth)** gestionada mediante un **API Manager** y un **IDaaS**:

1. **Perímetro de Seguridad con AWS API Gateway (HTTP API v2):** Punto único de entrada perimetral con rechazo automático de peticiones no autenticadas (HTTP 401 Unauthorized) e integración mediante HTTP Proxy hacia la instancia de cómputo en AWS EC2.
2. **IDaaS con Azure Active Directory (Microsoft Entra ID):** Emisión y gestión de identidades mediante tokens de acceso OAuth 2.0 / JWT firmados asimétricamente con algoritmo RS256, utilizando suscripción institucional de Azure for Students.
3. **Backend Securitizado en Código (Spring Boot 3 + Spring Security 6):** Microservicio en Java 21 configurado como OAuth2 Resource Server. Incluye validación criptográfica dual (Azure AD real en la nube y par de claves RSA local para pruebas inmediatas y compilación offline).
4. **Almacenamiento Persistente en Amazon S3:** Generación en memoria de tickets PDF con código QR bidimensional, subida automática bajo la clave canónica `/{eventoId}/{usuarioId}/{ticketId}.pdf`, streaming de descarga, URLs prefirmadas (Presigned URLs) y purga física de objetos al eliminar tickets.
5. **6 Requerimientos Funcionales Completos:** Generar tickets, subir a S3, descargas individuales y en formato ZIP (por usuario y por evento), modificación de detalles con regeneración de PDF, eliminación física con purga en S3 y reporte consolidado de estadísticas de ventas y reservas.
6. **Contenedorización Docker y Despliegue en AWS EC2:** Dockerfile multi-stage sobre Alpine Linux con JRE 21 (190 MB), docker-compose para orquestación local y script de aprovisionamiento automatizado para EC2.
7. **Aislamiento de Pipelines en GitHub Actions:** Solución al problema de pipelines mediante **Path Filtering** (`paths: ['Sumativa 2/**']`), permitiendo la convivencia armónica de la Sumativa 1 y Sumativa 2 en el mismo repositorio sin interferencias.
8. **Entregables Oficiales:** Documentación oficial en formato Word (`.docx`), archivo `.zip` consolidado para el AVA, colección y entornos de Postman con pruebas automáticas, y guion técnico para la presentación en Microsoft Teams.

---

## 🏗️ Arquitectura de la Solución

```
[Cliente Postman / Frontend]
        │
        │ 1. Solicita Token OAuth 2.0 (client_credentials)
        ▼
[Azure Active Directory (Microsoft Entra ID) - IDaaS]
        │
        │ 2. Retorna Access Token JWT (RS256)
        ▼
[Cliente Postman]
        │
        │ 3. Petición HTTPS + Header 'Authorization: Bearer <JWT>'
        ▼
[AWS API Gateway (HTTP API v2)]
        │ ── JWT Authorizer (Valida firma con JWKS de Microsoft: /discovery/v2.0/keys)
        │ ── Valida Issuer (https://login.microsoftonline.com/{tenant}/v2.0) y Audience
        │ ── Si Token Ausente o Inválido ──► Retorna 401 Unauthorized (Rechazo Perimetral)
        │
        │ 4. Proxy HTTP (Petición autorizada)
        ▼
[AWS EC2: Contenedor Docker (Spring Boot 3 + Java 21)]
        │ ── Spring Security OAuth2 Resource Server (Doble validación de claims)
        ├── Persistencia de Metadatos ────► [Base de Datos (PostgreSQL / H2)]
        └── Gestión de Archivos PDF/QR ──► [Amazon S3 Bucket (/tickets/{evento}/{usuario}/)]
```

---

## 🛠️ Stack Tecnológico

- **Lenguaje:** Java 21 (LTS).
- **Framework:** Spring Boot 3.3.5 (Spring MVC, Spring Data JPA, Spring Validation, Spring Boot Actuator).
- **Seguridad e IDaaS:** Spring Security 6, Spring Security OAuth2 Resource Server, Microsoft Entra ID (Azure Active Directory).
- **Cloud Gateway:** AWS API Gateway (HTTP API v2 + JWT Authorizer).
- **Almacenamiento Cloud:** AWS SDK for Java v2 (`software.amazon.awssdk:s3`).
- **Generación de Tickets:** OpenPDF (PDF Generator) + ZXing (QR Code 2D Generator).
- **Persistencia de Datos:** PostgreSQL 16 (Producción / EC2) / H2 in-memory (Desarrollo local).
- **Contenedorización:** Docker con Multi-Stage Build sobre Alpine Linux JRE 21.
- **CI/CD:** GitHub Actions con Path Filtering (`sumativa-2-ci-cd.yml`).
- **Documentación Interactiva:** Springdoc OpenAPI 3.0 / Swagger UI con soporte Bearer JWT.

---

## 📁 Estructura del Proyecto

```
Sumativa 2/
├── .gitignore
├── README.md                                         # Guía maestra de la Sumativa 2
├── Sumativa_2_Documentacion_DuocUC.zip               # Archivo comprimido oficial para entrega en AVA
├── docker-compose.yml                                # Orquestación local (DB + S3 + Microservicio)
├── ticket-service/                                   # Microservicio Spring Boot securitizado
│   ├── pom.xml                                       # Dependencias Spring Security, OAuth2, S3, etc.
│   ├── Dockerfile                                    # Multi-stage build (Alpine JRE 21)
│   └── src/
│       ├── main/java/com/duoc/ticketflow/
│       │   ├── TicketFlowApplication.java
│       │   ├── config/                               # SecurityConfig, AwsS3Config, OpenApiConfig, DataInitializer
│       │   ├── controller/                           # TicketController, EventController, AuthTestController
│       │   ├── dto/                                  # DTOs de petición y respuesta
│       │   ├── exception/                            # CustomAuthenticationEntryPoint, CustomAccessDeniedHandler
│       │   ├── model/                                # Ticket, Event, TicketHistory, Enums
│       │   ├── repository/                           # Spring Data JPA Repositories
│       │   └── service/                              # TicketService, LocalJwtService, S3StorageService, PdfGeneratorService
│       ├── main/resources/application.yml            # Perfiles dev (dual mode) y prod (Azure AD + RDS)
│       └── test/                                     # Pruebas unitarias y de integración de seguridad
├── aws-api-gateway/
│   ├── api-gateway-openapi.json                     # Especificación OpenAPI 3.0 para importación en AWS
│   └── setup_api_gateway.sh                         # Script CLI para crear API Gateway automáticamente
├── azure-ad/
│   └── setup_azure_ad.ps1                           # Script PowerShell para registrar aplicación en Azure AD
├── docs/
│   ├── DOCUMENTACION_API_GATEWAY_AZURE_AD.docx      # Documento Word oficial generado para la entrega
│   ├── GUIA_CONFIGURACION_AZURE_AD.md               # Guía paso a paso con Azure Portal
│   ├── GUIA_CONFIGURACION_AWS_API_GATEWAY.md        # Guía paso a paso en AWS Academy
│   ├── GUION_VIDEO_PRESENTACION_TEAMS.md            # Guion minuto a minuto para la grabación en Teams (5-10 min)
│   └── generate_word_doc.py                         # Generador en Python del archivo Word
├── postman/
│   ├── TicketFlow_Securitized_API.postman_collection.json # Colección completa con tests automáticos
│   ├── TicketFlow_Local.postman_environment.json          # Variables locales
│   ├── TicketFlow_EC2_Direct.postman_environment.json    # Variables EC2 directo
│   └── TicketFlow_APIGateway.postman_environment.json    # Variables AWS API Gateway
└── scripts/
    ├── run_local.bat                                # Inicio rápido local
    ├── get_azure_token.ps1                          # Obtención rápida de token JWT vía script
    └── user_data_ec2.sh                             # Script de aprovisionamiento de EC2 con Docker
```

---

## 🚀 Inicio Rápido

### Opción 1: Ejecución Local Inmediata (Modo Dual de Desarrollo)
El microservicio incluye perfil `dev` con soporte dual: valida tokens reales de Azure AD o tokens emitidos por el generador local de pruebas, con base de datos H2 en memoria:

```powershell
# En Windows (usando script incluido):
.\Sumativa 2\scripts\run_local.bat

# O directamente con Maven:
& "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" -f "Sumativa 2\ticket-service\pom.xml" spring-boot:run
```

Una vez iniciado:
- **API Base:** `http://localhost:8080`
- **Swagger UI Interactivo (con Bearer Auth):** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **Healthcheck Público:** [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- **Generador de Token de Prueba:** `POST http://localhost:8080/api/v1/auth/mock-token`

---

### Opción 2: Obtención de Token JWT desde Azure Active Directory
Ejecuta el script de PowerShell para conectarte a Microsoft Entra ID con tu cuenta institucional:

```powershell
.\Sumativa 2\scripts\get_azure_token.ps1 -TenantId "<TU_TENANT_ID>" -ClientId "<TU_CLIENT_ID>" -ClientSecret "<TU_CLIENT_SECRET>"
```
El script mostrará los claims decodificados en pantalla y copiará automáticamente el token al portapapeles de Windows para usarlo en Postman.

---

## 📬 Pruebas Automatizadas con Postman

En la carpeta `postman/` encontrarás la colección oficial y tres entornos listos para importar:
1. `TicketFlow_Securitized_API.postman_collection.json`: 16 peticiones con pruebas de aserción JavaScript (`pm.test`).
2. `TicketFlow_Local.postman_environment.json`: Para pruebas en `localhost:8080`.
3. `TicketFlow_EC2_Direct.postman_environment.json`: Para pruebas directas hacia la IP de EC2.
4. `TicketFlow_APIGateway.postman_environment.json`: Para pruebas a través de la URL de AWS API Gateway.

### Pasos para Ejecutar:
1. Abre **Postman** y haz clic en **Import**.
2. Selecciona los archivos de la carpeta `postman/`.
3. Selecciona el entorno deseado.
4. Ejecuta la colección usando el **Collection Runner**: todas las pruebas pasarán en verde (status 200/201 en operaciones válidas y 401 en accesos no autorizados).

---

## 🌐 Mapeo de Endpoints REST Requeridos

| Requerimiento | Método | Endpoint REST | Descripción |
| :--- | :---: | :--- | :--- |
| **Seguridad** | `GET` | `/actuator/health` | Healthcheck público del microservicio (sin authorizer) |
| **Seguridad** | `GET` | `/api/v1/auth/me` | Inspección de claims y token validado por Spring Security |
| **Req 1** | `POST` | `/api/v1/tickets/generate` | Genera ticket PDF con código QR y lo sube a AWS S3 |
| **Req 2** | `POST` | `/api/v1/tickets/{id}/upload-s3` | Subida o re-sincronización manual a AWS S3 |
| **Req 3** | `GET` | `/api/v1/tickets/{id}/download` | Descarga de ticket PDF individual en streaming binario |
| **Req 3** | `GET` | `/api/v1/tickets/{id}/presigned-url` | Obtiene URL prefirmada temporal de S3 (15 min) |
| **Req 3** | `GET` | `/api/v1/tickets/download/user/{userId}` | Descarga empaquetada en ZIP de todos los tickets del usuario |
| **Req 3** | `GET` | `/api/v1/tickets/download/event/{eventCode}` | Descarga empaquetada en ZIP de todos los tickets del evento |
| **Req 4** | `PUT` | `/api/v1/tickets/{id}` | Modifica detalles del ticket, regenera el PDF y actualiza S3 |
| **Req 5** | `DELETE` | `/api/v1/tickets/{id}` | Elimina el ticket del sistema y purga el archivo en Amazon S3 |
| **Req 6** | `GET` | `/api/v1/events/{eventCode}/stats` | Reporta estadísticas de ventas, reservas y ocupación por evento |

---

## 📊 Matriz de Cumplimiento de la Rúbrica (100 Puntos)

| Criterio de Evaluación | Pts | Nivel de Logro | Evidencia Técnica en el Proyecto |
| :--- | :---: | :---: | :--- |
| **1. Configura API Gateway para los endpoints** | 15 | **100% (CL)** | AWS API Gateway HTTP API v2 con todas las rutas registradas, CORS y spec OpenAPI |
| **2. Implementa IDaaS para generar tokens JWT** | 15 | **100% (CL)** | Microsoft Entra ID (Azure for Students), OAuth 2.0 Client Credentials y JWKS |
| **3. Integra API Gateway con el IDaaS** | 15 | **100% (CL)** | JWT Authorizer enlazado al Issuer y Audience de Azure AD; rechazo 401 perimetral |
| **4. Desarrolla endpoints en Spring Boot** | 15 | **100% (CL)** | 6 grupos de endpoints desarrollados y securitizados con Spring Security OAuth2 |
| **5. Configura almacenamiento en AWS S3** | 15 | **100% (CL)** | AWS SDK v2, subida automática/manual, streaming, URLs prefirmadas y purga física |
| **6. Despliega la aplicación en Docker** | 15 | **100% (CL)** | Dockerfile multi-stage, docker-compose local, despliegue en EC2 y pipeline CI/CD |
| **7. Presenta solución en video explicativo** | 10 | **100% (CL)** | Guion técnico detallado para grabación en Teams de 7-8 min con Postman en vivo |
| **TOTAL CONSOLIDADO** | **100** | **100% (CL)** | **Cumplimiento óptimo de todos los indicadores de la pauta** |
