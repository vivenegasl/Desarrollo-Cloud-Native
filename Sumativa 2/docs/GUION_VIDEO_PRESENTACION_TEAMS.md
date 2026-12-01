# Guion Técnico de Grabación en Microsoft Teams: Evaluación Sumativa 2
**Asignatura:** Desarrollo Cloud Native (CDY2204) - Duoc UC  
**Semana:** 6 (Sumativa 2)  
**Proyecto:** TicketFlow Securitized - Cloud Native  
**Duración Objetivo:** 7 a 9 minutos (Límite: mínimo 5 y máximo 10 minutos)  
**Modalidad:** Grabación en pareja mediante Microsoft Teams  
**Puntaje Objetivo:** 10 puntos (100% Completamente Logrado en Criterio 7)

---

## 👥 Reparto de Roles y Responsabilidades
- **Integrante 1 (Víctor Lind):** Arquitectura Cloud Native, IDaaS con Azure Active Directory (Microsoft Entra ID), Flujo de Autenticación OAuth 2.0 y rechazo perimetral 401, descargas y modificación.
- **Integrante 2 (Compañero/a):** AWS API Gateway con JWT Authorizer, generación de tickets con PDF/QR, Amazon S3, estadísticas, eliminación física y despliegue Docker en EC2.

---

## ⏱️ Cronograma Minuto a Minuto

```
[00:00 - 01:15] Minuto 1: Introducción, Objetivos y Arquitectura Cloud Native (Integrante 1)
[01:15 - 02:45] Minuto 2-3: IDaaS en Azure AD y Demostración de Seguridad 401 (Integrante 1)
[02:45 - 04:15] Minuto 3-4: AWS API Gateway + JWT Authorizer y Generación de Tickets S3 (Integrante 2)
[04:15 - 05:45] Minuto 5-6: Descarga por Usuario/Evento (ZIP) y Modificación (Integrante 1)
[05:45 - 07:15] Minuto 6-7: Estadísticas, Eliminación y Purga en S3 (Integrante 2)
[07:15 - 08:30] Minuto 7-8: Despliegue en Docker / EC2, GitHub Actions y Cierre (Ambos)
```

---

## 🎬 Guion Detallado de Diálogos y Pantallas

### Bloque 1: Introducción y Arquitectura (00:00 - 01:15)
- **Pantalla a compartir:** Diapositiva o diagrama de arquitectura (`plan_sumativa_2_cloud_native.md`).
- **Integrante 1 (Víctor):**
  > *"Hola, profesor y compañeros. Hoy junto a mi compañero/a presentaremos la Evaluación Sumativa 2 de la asignatura Desarrollo Cloud Native. En esta entrega construimos una solución empresarial para un sistema de reservas de eventos con tickets, integrando un API Gateway en AWS y un IDaaS en Azure Active Directory.*  
  > *Nuestra arquitectura cuenta con defensa en profundidad: las solicitudes entran a través de **AWS API Gateway**, el cual cuenta con un **JWT Authorizer** conectado al endpoint JWKS de **Microsoft Entra ID** en Azure for Students. El backend está desarrollado en **Spring Boot 3 con Java 21**, securitizado mediante **Spring Security OAuth2 Resource Server**, persistiendo archivos en **Amazon S3** y desplegado en contenedores **Docker** sobre una instancia **AWS EC2**."*

---

### Bloque 2: IDaaS en Azure AD y Rechazo Perimetral 401 (01:15 - 02:45)
- **Pantalla a compartir:** Portal de Azure (Microsoft Entra ID) y luego Postman.
- **Integrante 1 (Víctor):**
  > *(Muestra Azure Portal)* *"En Microsoft Entra ID registramos la aplicación `TicketFlow-Securitized-App`. Aquí pueden observar nuestro **Directory (Tenant) ID**, el **Application (Client) ID**, el Application ID URI `api://<client-id>`, el Scope de acceso `Tickets.ReadWrite` y el secreto de cliente configurado para el flujo OAuth 2.0 `client_credentials`.*  
  > *(Cambia a Postman - Entorno API Gateway o Local)*  
  > *Ahora pasamos a Postman. El primer requerimiento crítico de la rúbrica es demostrar la securitización estricta. Si ejecuto la petición `02. Seguridad: Rechazo sin Token JWT` enviando un GET a `/api/v1/tickets` sin cabecera Authorization..."*  
  > *(Hace clic en SEND)*  
  > *"Observamos un código **HTTP 401 Unauthorized**. El sistema rechaza inmediatamente la petición con un mensaje claro que indica que se requiere un token Bearer válido de Azure AD.*  
  > *Si enviamos un token falso o manipulado en la petición 03, el resultado es igualmente un rechazo 401.*  
  > *Ahora ejecutamos la petición `04. IDaaS: Obtener Token JWT`. Hacemos un POST al endpoint oficial `https://login.microsoftonline.com/{tenant}/oauth2/v2.0/token` de Azure AD. Obtenemos un código 200 OK con un token JWT firmado criptográficamente con RS256, el cual nuestro script guarda automáticamente en la variable de entorno `jwt_token`."*

---

### Bloque 3: AWS API Gateway y Requisito 1: Generar Ticket y Subir a S3 (02:45 - 04:15)
- **Pantalla a compartir:** Consola de AWS API Gateway y luego Postman.
- **Integrante 2:**
  > *(Muestra consola de AWS API Gateway)* *"En AWS API Gateway creamos una HTTP API v2 con un JWT Authorizer denominado `AzureAD-Authorizer`. El Issuer apunta al tenant de Azure AD de la institución y el Audience a nuestro Client ID, integrando las rutas hacia la IP pública de nuestra instancia EC2 en el puerto 8080.*  
  > *(Cambia a Postman)*  
  > *Para verificar que el token es reconocido por el backend, ejecutamos `05. IDaaS: Verificar Identidad y Claims` hacia `/api/v1/auth/me`. Spring Security decodifica el token y nos muestra el Subject, Tenant ID, Roles y fecha de expiración.*  
  > *A continuación demostramos el **Requisito 1: Generar tickets y subir a S3**. Ejecutamos la petición 06 enviando un POST con los datos del evento `evento123`, usuario `usr-victor-duoc` y categoría VIP.*  
  > *(Hace clic en SEND)*  
  > *Responde **201 Created**. El microservicio generó un ticket con código único, creó el documento PDF con código QR bidimensional, lo almacenó temporalmente en el sistema de archivos y lo sincronizó automáticamente en Amazon S3 bajo la ruta requerida: `/{eventoId}/{usuarioId}/{ticketId}.pdf`."*

---

### Bloque 4: Requisitos 2, 3 y 4: Subida a S3, Descargas y Modificación (04:15 - 05:45)
- **Pantalla a compartir:** Postman y Consola de AWS S3.
- **Integrante 1 (Víctor):**
  > *(En Postman)* *"El **Requisito 2: Subir tickets a S3** se evidencia en la petición 07 `/upload-s3`, permitiendo la re-sincronización manual garantizando alta disponibilidad.*  
  > *Para el **Requisito 3: Descargar tickets por usuario o evento**, contamos con tres modalidades:*  
  > *1. Descarga individual en streaming binario HTTP mediante la petición 08, devolviendo `Content-Type: application/pdf`.*  
  > *2. Enlace seguro temporal prefirmado con la petición 09 (`presigned-url`), válido por 15 minutos.*  
  > *3. Descarga empaquetada en formato ZIP. En la petición 10 invocamos `/download/user/{userId}` y el sistema empaqueta en vivo todos los tickets del usuario en un archivo `.zip`. Lo mismo en la petición 11 para todos los tickets emitidos para el evento.*  
  > *En el **Requisito 4: Modificar detalles del ticket**, ejecutamos la petición 12 con un PUT modificando el asiento a `VIP-STAGE-01`. El sistema actualiza los metadatos en base de datos, incrementa el contador de modificaciones, regenera el PDF con el nuevo código QR y actualiza el objeto en el bucket S3."*

---

### Bloque 5: Requisitos 5 y 6: Estadísticas y Eliminación con Purga S3 (05:45 - 07:15)
- **Pantalla a compartir:** Postman y Consola S3 / Base de Datos.
- **Integrante 2:**
  > *(En Postman)* *"El **Requisito 6: Reportar estadísticas de ventas y reservas por evento** lo ejecutamos en la petición 13 a `/api/v1/events/evento123/stats` (y su alternativa en `/api/v1/tickets/stats`). Vemos métricas en tiempo real: total de tickets emitidos, activos, recaudación total acumulada, porcentaje de ocupación del recinto y volumen de almacenamiento ocupado en S3.*  
  > *Finalmente, el **Requisito 5: Eliminar tickets específicos**. Ejecutamos la petición 15 enviando un DELETE a `/api/v1/tickets/{id}`.*  
  > *(Hace clic en SEND)*  
  > *Nos responde **200 OK**, confirmando la eliminación del ticket en base de datos y la purga del archivo PDF en Amazon S3.*  
  > *Para comprobar que la eliminación fue absoluta, ejecutamos la petición 16 consultando el ticket eliminado: obtenemos un **404 Not Found**, demostrando consistencia transaccional y limpieza de almacenamiento."*

---

### Bloque 6: Despliegue Docker en EC2, CI/CD y Conclusiones (07:15 - 08:30)
- **Pantalla a compartir:** Terminal SSH / EC2 y GitHub Actions.
- **Integrante 1 (Víctor):**
  > *(Muestra terminal o consola EC2)* *"Todo este microservicio está empaquetado en una imagen Docker ligera construida con Alpine Linux y JRE 21. En nuestra instancia EC2 de AWS Academy ejecutamos `docker ps`, donde podemos apreciar el contenedor `ticketflow-securitized` activo, saludable y exponiendo el puerto 8080."*
- **Integrante 2:**
  > *(Muestra GitHub Actions)* *"En GitHub implementamos un pipeline CI/CD en `.github/workflows/sumativa-2-ci-cd.yml`. Gracias al uso de `path filtering` (`paths: ['Sumativa 2/**']`), aislamos completamente la Sumativa 1 de la Sumativa 2, permitiendo compilación con Maven, pruebas unitarias de seguridad y publicación automática en Docker Hub sin conflictos de pipelines.*  
  > *Con esto demostramos el cumplimiento del 100% de la pauta de evaluación sumativa: API Gateway, Azure AD IDaaS, Spring Security con JWT, almacenamiento S3, Docker en EC2 y todas las operaciones funcionales."*
- **Ambos:**
  > *"Muchas gracias por su atención."*

---

## 📋 Checklist Rápido para Antes de Grabar
1. [ ] Instancia EC2 encendida y contenedor Docker corriendo (`docker ps`).
2. [ ] Credenciales de Azure AD (Tenant ID, Client ID, Client Secret) cargadas en Postman.
3. [ ] Colección de Postman importada y variable `baseUrl` configurada (API Gateway o EC2).
4. [ ] Probar la ejecución completa de la colección una vez con el **Collection Runner** para verificar que todas las pruebas pasen en verde.
5. [ ] Configurar audio y cámara de ambos integrantes en Teams.
6. [ ] Duración controlada: verificar que el cronómetro marque entre 5 y 10 minutos antes de detener la grabación.
