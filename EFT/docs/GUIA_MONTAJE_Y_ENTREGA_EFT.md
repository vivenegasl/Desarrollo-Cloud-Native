# Guía Maestra Completa EFT: De Cero a la Entrega (Dónde Sacar Cada Dato y Dónde Ponerlo)
**Asignatura:** Desarrollo Cloud Native (CDY2204) — Duoc UC

---

## 🤖 ¿Qué puedo montar yo desde consola y qué debes hacer tú en el navegador?
- **Lo que TÚ debes hacer en las consolas web** *(no tengo tus sesiones web ni los CLIs `aws`/`az`/`oci` están instalados en tu PC)*:
  1. Encender tu Lab de AWS Academy y revisar EC2/S3/API Gateway.
  2. Crear tu base Oracle Autonomous Database y ejecutar el script SQL en el navegador.
  3. Hacer los clics de configuración dentro de **Azure AD B2C** (toma ~5 min).
  4. Pegar los secrets en GitHub (`Settings → Secrets`).
- **Lo que YO SÍ puedo ejecutar directo por ti desde esta consola** apenas me pases tu IP de EC2 (y opcionalmente la ruta a tu archivo `.pem`):
  1. Actualizar `api-gateway-openapi.json` y Postman con tu IP real y tu Invoke URL.
  2. Hacer `git add`, `git commit` y `git push` para disparar el pipeline CI/CD.
  3. Conectarme vía `ssh` a tu EC2 para revisar logs, probar `docker ps`, verificar `/mnt/efs/tickets` o levantar los contenedores si algo falla.

---

## 🗺️ TABLA MAPA: Dónde Rescatar Cada Dato y Dónde Ponerlo

| Dato que necesitas | Dónde lo RESCATAS (Origen exacto) | Dónde lo PONES (Destino exacto) |
| :--- | :--- | :--- |
| **`EC2_HOST`** *(IP pública)* | Consola AWS → **EC2 → Instances** → selecciona tu instancia → **Public IPv4 address** | 1) GitHub Secret `EC2_HOST`<br>2) `EFT/aws-api-gateway/api-gateway-openapi.json`<br>3) Redirect URI SPA en Azure B2C (`https://<IP>`)<br>4) ACL de Oracle Cloud |
| **`ORACLE_URL`** | Consola Oracle Cloud → tu BD → **Database Connection** → cambiar *TLS Authentication* a **TLS** → copiar cadena **`high`** | GitHub Secret **`ORACLE_URL`** con el prefijo **`jdbc:oracle:thin:@`** delante |
| **`ORACLE_USER`** | Al crear la BD en Oracle Cloud | GitHub Secret **`ORACLE_USER`** = `ADMIN` |
| **`ORACLE_PASSWORD`** | Contraseña que definiste al crear la BD en Oracle | GitHub Secret **`ORACLE_PASSWORD`** |
| **`AZURE_TENANT_ID`** | Azure AD B2C → `TicketFlow-Securitized-App` → *Id. de directorio* | Ya puesto en GitHub Secret (`1574b27f-a994-4597-80cc-40e9369e1921`) |
| **`AZURE_CLIENT_ID`** | Azure AD B2C → `TicketFlow-Securitized-App` → *Id. de aplicación* | Ya puesto en GitHub Secret (`59dbb82f-4bd4-4230-a236-7613abcfdd45`) |
| **`AZURE_JWK_SET_URI`** | `https://victorlindzay.b2clogin.com/victorlindzay.onmicrosoft.com/discovery/v2.0/keys?p=b2c_1_susi` | Ya puesto en GitHub Secret |
| **`AWS_S3_BUCKET`** | Consola AWS → **S3** → nombre de tu bucket (`ticketflow-storage-duoc-vjvl`) | Ya puesto en GitHub Secret |
| **Invoke URL (API Gateway)** | Consola AWS → **API Gateway** → `TicketFlow-EFT-APIGateway` → **Stages (`$default`)** → **Invoke URL** | 1) Postman variables `bffUrl` y `backendUrl`<br>2) Frontend campo *URL Base BFF / AWS API Gateway* |

---

## FASE 1: AWS Academy (Reciclas EC2, S3 y EFS — 4 min)

1. Entra a **AWS Academy Learner Lab → Start Lab → AWS**.
2. Ve a **EC2 → Instances** → enciende tu misma instancia de la Sumativa 1/2 → copia su **Public IPv4 address**.
3. En **Security → Security Group → Edit inbound rules**, asegúrate de tener abiertos (Source `0.0.0.0/0`):
   - `22` (SSH), `80` (Frontend HTTP), `443` (Frontend HTTPS), `8080` (`ticket-service`), `8081` (`ticket-bff`), `15672` (RabbitMQ UI).
4. En **Actions → Security → Modify IAM role** de la EC2, confirma que tenga **`LabRole`**.
5. En **S3**, verifica tu bucket `ticketflow-storage-duoc-vjvl`.
6. *(Automático)* El pipeline y `docker-compose.yml` ya montan `/mnt/efs/tickets:/mnt/efs/tickets`, reutilizando tu EFS de la Sumativa 1.

---

## FASE 2: Oracle Cloud Autonomous Database (10 min)

1. Entra a [https://cloud.oracle.com](https://cloud.oracle.com) → Menú (☰) → **Oracle Database → Autonomous Database → Create Autonomous Database**.
   - Nombre: `ticketflowdb`, Workload: **Transaction Processing**, Always Free si está disponible, Usuario: **`ADMIN`**, define tu contraseña (evita `$` o `&`), Network: **Secure access from everywhere**.
2. Cuando pase a **Available** (verde):
   - En **Network → Mutual TLS (mTLS) authentication → Edit**: desmarca mTLS (*Not Required*) y guarda.
   - En **Access Control List → Edit**: agrega la **IP pública de tu EC2** y guarda.
   - Haz clic en **Database Connection** → despliega *TLS Authentication* y elige **`TLS`** → copia la cadena **`ticketflowdb_high`**.
   - Tu `ORACLE_URL` será: `jdbc:oracle:thin:@<CADENA_COPIADA>`
3. Haz clic en **Database Actions → SQL** (SQL Worksheet), pega el contenido completo de **`EFT/oracle/schema_eft.sql`** y presiona **Run Script (F5)** para crear `EVENTS`, `EFT_PURCHASE_ORDERS`, `TICKETS`, `TICKET_HISTORY` y `TICKET_QUEUE_CONSUMED_S3`.

---

## FASE 3: Azure AD B2C — NO creas tenant nuevo, solo completas 4 cosas en tu App actual (6 min)

> Entra a [https://portal.azure.com](https://portal.azure.com) → clic arriba a la derecha en tu perfil → **Switch directory** → **`victorlindzay`** → busca **`Azure AD B2C`**.

### 3.1. Redirect URIs (para Postman PKCE + Frontend)
1. Ve a **Registros de aplicaciones** → **`TicketFlow-Securitized-App`** (`59dbb82f-4bd4-4230-a236-7613abcfdd45`).
2. Menú izquierdo → **Autenticación** (*Authentication*):
   - Clic en **+ Agregar una plataforma** → **Aplicación de página única (SPA)**:
     - Agrega **`https://oauth.pstmn.io/v1/browser-callback`** *(para Postman con navegador)*
     - Agrega **`https://oauth.pstmn.io/v1/callback`** *(respaldo Postman)*
     - Agrega **`https://54.163.222.236`** *(para tu Frontend)*
     - Agrega **`http://localhost`**
   - En **Flujo de concesión implícita e híbridos**, marca: `[x] Access tokens` y `[x] ID tokens`.
   - En **Configuración avanzada → Permitir flujos de clientes públicos**, marca **Sí (Yes)**.
   - Clic en **Guardar**.

### 3.2. Exponer API + Permisos (OBLIGATORIO para que Postman PKCE devuelva `access_token` no vacío)
1. En la misma app `TicketFlow-Securitized-App`, ve a **Exponer una API** (*Expose an API*):
   - Junto a *URI de id. de aplicación*, haz clic en **Agregar** (*Set*) y pon exactamente:  
     **`https://victorlindzay.onmicrosoft.com/api`** → **Guardar**.
   - Clic en **+ Agregar un ámbito** (*Add a scope*):
     - Nombre del ámbito (*Scope name*): **`Tickets.ReadWrite`**
     - Nombre y descripción para consentimiento: `Acceso total a TicketFlow EFT`
     - Estado: **Habilitado** → **Agregar ámbito**.
2. Menú izquierdo → **Permisos de API** (*API permissions*):
   - Clic en **+ Agregar un permiso** → pestaña **Mis API** (*My APIs*) → elige **`TicketFlow-Securitized-App`**.
   - Marca **`Tickets.ReadWrite`** → **Agregar permisos**.
   - Clic en el botón **Conceder consentimiento de administrador para victorlindzay** (*Grant admin consent*) → **Sí**.

### 3.3. Los 2 Roles (`ADMIN` y `USER`/`cliente`) en `B2C_1_susi`
- Ve a **Azure AD B2C → Flujos de usuario → `B2C_1_susi` → Notificaciones de aplicación** (*Application claims*):
  - Marca **`Display Name`**, **`Email Addresses`** y **`Job Title`** (y si quieres usar `consultaRole` como atributo de registro, créalo en *User attributes* y márcalo tanto en *User attributes* como en *Application claims* de `B2C_1_susi`).
  - Clic en **Guardar**.
- Ve a **Azure AD B2C → Usuarios**:
  - Edita tu usuario 1 → *Información del trabajo → Puesto (`Job title`)* = **`ADMIN`** → Guardar.
  - Crea o edita un usuario 2 (`cliente@duocuc.cl`) → *Puesto (`Job title`)* = **`USER`** → Guardar.

---

## FASE 4: GitHub Secrets + Push + Despliegue en EC2 (5 min)

1. En **GitHub → tu repo → Settings → Secrets and variables → Actions**:
   - Actualiza **`EC2_HOST`** = `54.163.222.236`
   - Agrega **`ORACLE_URL`** = `jdbc:oracle:thin:@<CADENA_TLS_DE_FASE_2>`
   - Agrega **`ORACLE_USER`** = `ADMIN`
   - Agrega **`ORACLE_PASSWORD`** = `<TU_CONTRASEÑA_ORACLE>`
   - **IMPORTANTE:** Si en Secrets tienes `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` antiguos de semanas pasadas, **bórralos** para que la EC2 use `LabRole` automáticamente.
2. En esta consola (puedes decirme **"haz el push"** y lo corro yo) o en tu PowerShell:
   ```powershell
   git add .
   git commit -m "feat(eft): plataforma EFT completa con EFS, S3, RabbitMQ, Oracle y PKCE"
   git push origin main
   ```
3. En **GitHub → Actions**, verifica en verde **`CI/CD Pipeline - EFT Cloud Native Platform`** (~4–5 min).

---

## FASE 5: AWS API Gateway (3 min)

1. En **`EFT/aws-api-gateway/api-gateway-openapi.json`** reemplaza `${EC2_PUBLIC_IP}` por tu IP de EC2 (o pásame tu IP y te lo edito al instante).
2. En **AWS Console → API Gateway**:
   - Si reciclas el de Sumativa 2 (`pefyiqfs34`): entra a tu API → menú izquierdo **Volver a importar** (*Reimport*) → sube `api-gateway-openapi.json`.
   - O crea uno nuevo: **Create API → HTTP API → Import** → sube `api-gateway-openapi.json`.
3. Copia la **Invoke URL** (`https://xxxxxxxxxx.execute-api.us-east-1.amazonaws.com`).

---

## FASE 6: Probar en Postman (Frontend OAuth 2.0 PKCE) + Grabar + Entregar

1. Importa **`EFT/postman/TicketFlow_EFT.postman_collection.json`** en Postman.
2. En las variables de la colección, pon tu **Invoke URL** en `bffUrl` y `backendUrl`.
3. En la raíz de la colección → pestaña **Authorization** → **Get New Access Token** → se abrirá tu navegador con `victorlindzay.b2clogin.com` → inicia sesión con tu cuenta `ADMIN` → clic en **Use Token** (copia también ese Access Token a `adminToken`, y luego repite con tu usuario `USER` hacia `userToken`).
4. Ejecuta las peticiones `01` a `11` (incluyendo `401`, `403`, `202`, `200`, `409 Conflict`).
5. Graba tu video en Teams (6–9 min) siguiendo **`EFT/docs/GUION_VIDEO_EFT.md`**, pega tus capturas en **`EFT/docs/DOCUMENTACION_EFT_CLOUD_NATIVE.docx`**, actualiza **`EFT/EFT_Documentacion_DuocUC.zip`** y sube el ZIP + link de GitHub + link de Teams al AVA.
