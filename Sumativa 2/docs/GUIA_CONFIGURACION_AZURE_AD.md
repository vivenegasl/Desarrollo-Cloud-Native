# Guía de Configuración: Azure Active Directory (Microsoft Entra ID) como IDaaS
**Asignatura:** Desarrollo Cloud Native (CDY2204) - Duoc UC  
**Evaluación:** Sumativa 2 - Semana 6  
**Criterio Evaluado:** Criterio 2 (Implementa IDaaS para generar tokens JWT - 15 pts)

---

## 🎯 Objetivo
Configurar **Microsoft Entra ID (Azure Active Directory)** utilizando tu cuenta institucional de **Azure for Students** para implementar un proveedor de identidad en la nube (**IDaaS - Identity as a Service**).

El IDaaS permitirá:
1. Autenticar clientes y usuarios mediante el estándar abierto **OAuth 2.0 / OpenID Connect**.
2. Emitir tokens de acceso **JWT (JSON Web Token)** firmados criptográficamente con algoritmo **RS256** mediante el par de claves públicas expuestas en el endpoint **JWKS** oficial de Microsoft.
3. Proteger perimetralmente **AWS API Gateway** y a nivel de código el backend **Spring Boot** mediante **Spring Security**.

```
                           [Azure Active Directory (Microsoft Entra ID)]
                                          │
                   ┌──────────────────────┴──────────────────────┐
                   │                                             │
                   ▼                                             ▼
       [Endpoint Token OAuth 2.0]                    [Endpoint JWKS Público]
  POST /oauth2/v2.0/token                        GET /discovery/v2.0/keys
  (Emite JWT firmado para Postman)              (Claves RSA para validar firma)
                   │                                             │
                   ▼                                             ▼
       [Bearer Access Token]                       [AWS API Gateway & Spring Security]
```

---

## 📋 Requisitos Previos
1. Acceso a una suscripción de **Azure for Students** o cuenta institucional de Duoc UC en [https://portal.azure.com](https://portal.azure.com).
2. Permisos para crear registros de aplicaciones en Microsoft Entra ID.

---

## 🚀 Paso a Paso: Configuración en Azure AD B2C (Tenant Propio en Azure)

> **Nota importante para cuentas Duoc UC / Azure for Students:**  
> En cuentas institucionales, el directorio principal de la universidad restringe el acceso a Microsoft Entra ID. La forma correcta de trabajar es **crear un Tenant de Azure AD B2C** propio en tu suscripción y luego **cambiar de directorio** hacia ese nuevo tenant.

### Paso 1: Crear el Tenant de Azure AD B2C y Cambiar de Directorio
1. En [https://portal.azure.com](https://portal.azure.com), busca **Azure AD B2C** (o crea un recurso nuevo -> busca **Azure Active Directory B2C** -> **Create**).
2. Selecciona **Create a new Azure AD B2C Tenant**:
   - **Organization name:** `TicketFlow Duoc`
   - **Initial domain name:** un nombre único en minúsculas (ej. `ticketflowduoc2026`). Tu dominio será `ticketflowduoc2026.onmicrosoft.com`.
   - **Country/Region:** `Chile` (o `United States`).
   - **Subscription / Resource Group:** selecciona tu suscripción de **Azure for Students** y crea o elige un Resource Group.
3. Haz clic en **Review + create** -> **Create** (demora ~1 minuto).
4. Una vez creado, haz clic en el enlace para abrir el tenant, o arriba a la derecha en tu perfil -> **Switch directory** (Cambiar de directorio) -> elige tu nuevo tenant `TicketFlow Duoc`.

---

### Paso 2: Registrar la Aplicación (App Registration) en el Tenant B2C
1. Ya dentro de tu nuevo tenant B2C, busca arriba **Azure AD B2C** y entra al panel.
2. En el menú izquierdo, haz clic en **App registrations** -> **+ New registration**:
   - **Name:** `TicketFlow-Securitized-App`
   - **Supported account types:** Selecciona la tercera opción:  
     *Accounts in any identity provider or organizational directory (for authenticating users with user flows)*
   - **Redirect URI:** Selecciona **Web** y coloca `https://jwt.ms`  
     *(Esto permite ver y copiar el token JWT al instante al probar el flujo).*
   - Marca la casilla **Permissions -> Grant admin consent to openid and offline_access permissions**.
3. Haz clic en **Register**.
4. En **Overview** (Vista general), copia y guarda:
   - **Application (client) ID** (`<CLIENT_ID>`)
   - **Directory (tenant) ID** (`<TENANT_GUID>`)

---

### Paso 3: Habilitar Tokens en Authentication y Exponer API
1. En el menú izquierdo de tu App (`TicketFlow-Securitized-App`), ve a **Authentication**:
   - En **Platform configurations -> Web**, haz clic en **Add URI** y agrega también: `https://oauth.pstmn.io/v1/callback`
   - Más abajo, en **Implicit grant and hybrid flows**, marca las **2 casillas**:
     - `[x] Access tokens (used for implicit flows)`
     - `[x] ID tokens (used for implicit and hybrid flows)`
   - Haz clic en **Save** arriba.
2. En **Expose an API**:
   - Junto a *Application ID URI*, haz clic en **Set** y guarda (`https://<NOMBRE_TENANT>.onmicrosoft.com/<CLIENT_ID>` o `api://<CLIENT_ID>`).
   - En **+ Add a scope**:
     - Scope name: `Tickets.ReadWrite`
     - Admin consent display name & description: `Acceso a Tickets`
     - State: **Enabled** -> **Add scope**.
3. *(Opcional para flujo ROPC / Postman)*: En **Certificates & secrets**, crea un **+ New client secret** si usarás flujo OAuth 2.0 con secreto.

---

### Paso 4: Crear el Flujo de Usuario (User Flow) en Azure AD B2C
1. Vuelve al menú principal de **Azure AD B2C** (breadcrumb superior).
2. En el menú izquierdo, bajo *Policies*, haz clic en **User flows** -> **+ New user flow**.
3. Elige **Sign up and sign in** (Versión: *Recommended*) -> **Create**.
4. Configura:
   - **Name:** `susi` (Azure lo guardará como `B2C_1_susi`).
   - **Identity providers:** marca **Email signup**.
   - **Multifactor authentication:** déjalo en *Off* (Email / Disabled) para pruebas rápidas.
   - **User attributes and token claims:** marca `Display Name`, `Email Addresses`, `Given Name` (tanto en *Collect attribute* como en *Return claim*).
5. Haz clic en **Create**.

---

### Paso 5: Obtener URLs de Descubrimiento (Issuer y JWKS) y Probar Token JWT
1. Entra a tu flujo recién creado `B2C_1_susi`.
2. Haz clic en el botón superior **Run user flow** (Ejecutar flujo de usuario):
   - Verás en la parte superior un enlace azul en **OpenID Connect configuration** (termina en `/.well-known/openid-configuration`).
   - Ábrelo en una nueva pestaña y copia **2 valores exactos**:
     - `"issuer"`: Ejemplo `https://<TENANT>.b2clogin.com/<TENANT_GUID>/v2.0/` *(Usar en AWS API Gateway).*
     - `"jwks_uri"`: Ejemplo `https://<TENANT>.b2clogin.com/<TENANT>.onmicrosoft.com/B2C_1_susi/discovery/v2.0/keys` *(Usar en variable `AZURE_JWK_SET_URI` de Spring Boot).*
3. En la misma pantalla de **Run user flow**, asegúrate de que **Reply URL** sea `https://jwt.ms` y haz clic en el botón **Run user flow**:
   - Regístrate con tu correo (o inicia sesión).
   - Azure B2C te redirigirá a `https://jwt.ms` mostrando tu **Token JWT decodificado** y el texto completo del token arriba listo para copiar con un clic y pegarlo en Postman (`Authorization -> Bearer Token`).

---

## 🔑 Endpoint OAuth 2.0 y Estructura del Token JWT

Microsoft Entra ID expone los siguientes endpoints para tu tenant:

| Tipo de Endpoint | URL en Azure |
| :--- | :--- |
| **Token Endpoint (OAuth 2.0 v2.0)** | `https://login.microsoftonline.com/<TENANT_ID>/oauth2/v2.0/token` |
| **Authorization Endpoint (v2.0)** | `https://login.microsoftonline.com/<TENANT_ID>/oauth2/v2.0/authorize` |
| **OpenID Discovery / JWKS** | `https://login.microsoftonline.com/<TENANT_ID>/discovery/v2.0/keys` |

---

## 🧪 Cómo Obtener un Token JWT en Tiempo Real

### Opción A: Mediante Script de PowerShell (Incluido)
Ejecuta el script proporcionado en la carpeta `scripts/`:
```powershell
.\Sumativa 2\scripts\get_azure_token.ps1 -TenantId "<TU_TENANT_ID>" -ClientId "<TU_CLIENT_ID>" -ClientSecret "<TU_CLIENT_SECRET>"
```
El script solicitará el token a Azure AD, lo validará e imprimirá sus claims, copiándolo automáticamente al portapapeles.

---

### Opción B: Mediante cURL / Terminal
```bash
curl -X POST "https://login.microsoftonline.com/<TENANT_ID>/oauth2/v2.0/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=client_credentials" \
  -d "client_id=<CLIENT_ID>" \
  -d "client_secret=<CLIENT_SECRET>" \
  -d "scope=api://<CLIENT_ID>/.default"
```

**Respuesta Exitosa de Azure AD:**
```json
{
  "token_type": "Bearer",
  "expires_in": 3599,
  "ext_expires_in": 3599,
  "access_token": "eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiIsImtpZCI6..."
}
```

---

### Opción C: Configuración Nativa en Postman (OAuth 2.0)
En la colección de Postman entregada:
1. Abre la pestaña **Authorization** de la colección.
2. Selecciona **Type**: `OAuth 2.0`.
3. Configura:
   - **Grant Type**: `Client Credentials`
   - **Access Token URL**: `https://login.microsoftonline.com/<TENANT_ID>/oauth2/v2.0/token`
   - **Client ID**: `{{azure_client_id}}`
   - **Client Secret**: `{{azure_client_secret}}`
   - **Scope**: `api://{{azure_client_id}}/.default`
4. Haz clic en el botón naranja **Get New Access Token**.
5. Postman conectará con Azure AD, descargará el token y lo inyectará en todas las peticiones con el encabezado:  
   `Authorization: Bearer <access_token>`.

---

## 🔍 Inspección del Token JWT
Puedes copiar el `access_token` obtenido y pegarlo en [https://jwt.io](https://jwt.io) para verificar sus componentes criptográficos:
- **Header:**
  ```json
  {
    "typ": "JWT",
    "alg": "RS256",
    "kid": "kI... (Identificador de clave en JWKS)"
  }
  ```
- **Payload (Claims):**
  ```json
  {
    "aud": "api://<CLIENT_ID>",
    "iss": "https://login.microsoftonline.com/<TENANT_ID>/v2.0",
    "iat": 1733000000,
    "exp": 1733003600,
    "tid": "<TENANT_ID>",
    "roles": ["Tickets.ReadWrite"]
  }
  ```

---

## ✅ Cumplimiento con la Rúbrica
- **Criterio 2 (15 pts):** Implementa IDaaS correctamente para generar tokens JWT que aseguran el acceso autorizado a todos los endpoints del sistema.
