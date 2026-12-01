# Guía de Configuración: AWS API Gateway con JWT Authorizer (Azure AD)
**Asignatura:** Desarrollo Cloud Native (CDY2204) - Duoc UC  
**Evaluación:** Sumativa 2 - Semana 6  
**Criterios Evaluados:** Criterio 1 (Configuración de API Gateway - 15 pts) y Criterio 3 (Integración API Gateway con IDaaS - 15 pts)

---

## 🎯 Objetivo de la Configuración
Aprovisionar un **AWS API Gateway (HTTP API v2)** en la consola de **AWS Academy Learner Lab** para actuar como puerta de enlace perimetral segura ante el microservicio Spring Boot desplegado en **AWS EC2**, validando criptográficamente los tokens JWT emitidos por **Azure Active Directory (Microsoft Entra ID)** antes de permitir cualquier invocación al backend.

```
[Cliente Postman] 
       │
       │  1. HTTPS Request + Header 'Authorization: Bearer <JWT>'
       ▼
[AWS API Gateway (HTTP API v2)]
  ├── JWT Authorizer (Azure AD)
  │     ├── Valida Firma Criptográfica con JWKS de Microsoft
  │     ├── Valida Issuer (https://login.microsoftonline.com/{tenant}/v2.0)
  │     └── Valida Audience ({client_id})
  │
  ├── Si Token es Inválido o Ausente ────► Retorna HTTP 401 Unauthorized (Rechazo Perimetral)
  │
  └── Si Token es Válido ────────────────► HTTP Proxy hacia EC2 (http://{EC2_IP}:8080/api/v1/...)
                                                   │
                                                   ▼
                                        [Backend Spring Boot en EC2]
```

---

## 📋 Requisitos Previos
1. Instancia **AWS EC2** con el microservicio Spring Boot ejecutándose en el puerto `8080`.
2. Dirección IP Pública o DNS de la instancia EC2 (ej. `3.80.120.45`).
3. Security Group de la instancia EC2 con el puerto `8080` abierto (`TCP 8080` desde `0.0.0.0/0` o desde el rango de API Gateway).
4. **Tenant ID** y **Client ID** de la aplicación registrada en **Azure Active Directory (Microsoft Entra ID)** en tu suscripción Azure for Students.

---

## 🚀 Método 1: Creación Paso a Paso mediante la Consola Web de AWS Academy

### Paso 1: Iniciar el Servicio API Gateway
1. En la consola de AWS Academy, abre el buscador superior y escribe **API Gateway**.
2. Haz clic en **Amazon API Gateway**.
3. En el panel principal, busca la tarjeta **HTTP API** y haz clic en **Build** (Crear).

### Paso 2: Crear la HTTP API e Integración Inicial
1. En **Create an API**:
   - Selecciona **Add integration**: elige **HTTP**.
   - **Method**: selecciona `ANY`.
   - **URL**: ingresa la dirección de tu EC2:  
     `http://<IP_PUBLICA_EC2>:8080/api/v1/{proxy}`  
     *(Ejemplo: `http://3.80.120.45:8080/api/v1/{proxy}`)*
   - **API name**: ingresa `TicketFlow-Securitized-APIGW`.
2. Haz clic en **Next**.

### Paso 3: Configurar las Rutas (Routes)
1. En la tabla de rutas:
   - Configura la ruta proxy general:
     - **Method**: `ANY`
     - **Resource path**: `/api/v1/{proxy+}`
     - **Integration**: la integración HTTP creada en el paso anterior.
2. Añade una ruta pública para el healthcheck de EC2:
   - Haz clic en **Add route**.
   - **Method**: `GET`
   - **Resource path**: `/actuator/health`
3. Haz clic en **Next**.

### Paso 4: Configurar los Stages
1. En la pantalla de Stages, mantén el stage por defecto:
   - **Stage name**: `$default`
   - **Auto-deploy**: asegurarse de que esté marcado como **ON** (Habilitado).
2. Haz clic en **Next** y luego en **Create**.

---

### Paso 5: Configurar CORS (Cross-Origin Resource Sharing)
Para permitir que clientes web, Swagger UI y herramientas externas consuman la API:
1. En el menú lateral izquierdo de tu API, haz clic en **CORS**.
2. Haz clic en **Configure**.
3. Ingresa los siguientes valores:
   - **Access-Control-Allow-Origin**: `*`
   - **Access-Control-Allow-Headers**: `authorization, content-type, x-requested-with, accept, origin`
   - **Access-Control-Allow-Methods**: `GET, POST, PUT, DELETE, OPTIONS, PATCH`
   - **Access-Control-Expose-Headers**: `content-disposition, x-ticket-code, x-s3-key`
4. Haz clic en **Save**.

---

### Paso 6: Crear el JWT Authorizer con Azure Active Directory
Este es el paso fundamental para cumplir con los criterios 1, 2 y 3 de la rúbrica:

1. En el menú lateral izquierdo, haz clic en **Authorization** (o **Authorizers**).
2. Selecciona la pestaña **Manage authorizers** y haz clic en **Create**.
3. Configura los siguientes campos con exactitud:
   - **Authorizer type**: Selecciona **JWT**.
   - **Name**: `AzureAD-Authorizer`.
   - **Identity source**: Ingresa:  
     `$request.header.Authorization`
   - **Issuer URL**: Ingresa la URL de emisión exacta obtenida del OpenID configuration de tu flujo Azure AD B2C:  
     `https://<NOMBRE_TENANT>.b2clogin.com/<TU_TENANT_GUID>/v2.0/`  
     *(Nota: verifica en el JSON de `.well-known/openid-configuration` de tu User Flow si lleva barra `/` al final; en B2C siempre lleva `/` al final, mientras que en Entra ID estándar es `https://login.microsoftonline.com/<TU_TENANT_ID>/v2.0`)*.
   - **Audience**: Ingresa el **Application (client) ID** de tu aplicación registrada en Azure AD B2C:  
     `<TU_CLIENT_ID>`  
     *(Haz clic en **Add audience** para registrarlo).*
4. Haz clic en **Save**.

---

### Paso 7: Asociar el JWT Authorizer a las Rutas Protegidas
1. En la misma pantalla de **Authorization**, dirígete a la pestaña **Attach authorizers to routes**.
2. Selecciona la ruta:  
   `ANY /api/v1/{proxy+}`
3. Haz clic en **Attach authorizer**.
4. Selecciona **AzureAD-Authorizer** de la lista desplegable.
5. Haz clic en **Attach**.
6. **Importante:** La ruta `GET /actuator/health` debe quedar **sin authorizer** para permitir comprobaciones de salud automáticas sin requerir autenticación.

---

## 🛠️ Método 2: Importación con 1 Clic usando la Especificación OpenAPI

Si prefieres aprovisionar todo de manera automatizada:
1. Abre el archivo `Sumativa 2/aws-api-gateway/api-gateway-openapi.json`.
2. Reemplaza en el archivo los siguientes marcadores:
   - `${EC2_PUBLIC_IP}` por la IP pública de tu instancia EC2.
   - `${AZURE_TENANT_ID}` por tu Directory (tenant) ID de Azure.
   - `${AZURE_CLIENT_ID}` por tu Application (client) ID de Azure.
3. En la consola de AWS API Gateway:
   - Haz clic en **Create API** -> **HTTP API** -> **Import**.
   - Selecciona el archivo `api-gateway-openapi.json` editado.
   - Haz clic en **Import**.
4. ¡Todas las rutas, integraciones CORS y el JWT Authorizer quedarán configurados instantáneamente!

---

## 🧪 Verificación y Pruebas de Funcionamiento

Obtén la URL base de tu API Gateway desde la pantalla de detalles (ejemplo: `https://abc123xyz.execute-api.us-east-1.amazonaws.com`).

### Caso de Prueba 1: Rechazo Perimetral sin Token (401 Unauthorized)
Ejecuta en tu terminal o en Postman:
```bash
curl -i https://<API_GATEWAY_URL>/api/v1/tickets
```
**Resultado Esperado en API Gateway:**
```http
HTTP/2 401 Unauthorized
content-type: application/json
content-length: 26

{"message":"Unauthorized"}
```
*(El API Gateway bloquea el acceso en el perímetro de AWS sin consumir recursos del backend en EC2).*

---

### Caso de Prueba 2: Rechazo con Token Falso o Expirado (401 Unauthorized)
```bash
curl -i -H "Authorization: Bearer token_falso_invalido" https://<API_GATEWAY_URL>/api/v1/tickets
```
**Resultado Esperado:**
```http
HTTP/2 401 Unauthorized
{"message":"Unauthorized"}
```

---

### Caso de Prueba 3: Acceso Exitoso con Token JWT Válido de Azure AD
```bash
curl -i -H "Authorization: Bearer <TU_ACCESS_TOKEN_REAL>" https://<API_GATEWAY_URL>/api/v1/tickets
```
**Resultado Esperado:**
```http
HTTP/2 200 OK
content-type: application/json

[ ... lista de tickets retornada por el microservicio Spring Boot ... ]
```

---

## ✅ Resumen de Indicadores de la Rúbrica Cubiertos
- **Criterio 1 (15 pts):** Todos los endpoints registrados en API Gateway, securitizados, con accesibilidad y funcionalidad completa.
- **Criterio 3 (15 pts):** API Gateway completamente integrado con el IDaaS mediante JWT Authorizer, garantizando autenticación y autorización seguras.
