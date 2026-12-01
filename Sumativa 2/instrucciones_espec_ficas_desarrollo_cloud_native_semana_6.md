**Duoc UC ONLINE**

**Semana 6**

**Desarrollo Cloud Native**

# Instrucciones Específicas

## Descripción de la actividad

En esta sexta semana deberán realizar una actividad sumativa de manera grupal llamada "Construyendo una solución Cloud Native considerando la gestión de usuario y componentes", donde deberán desarrollar un backend securitizado en su código a partir de un caso planteado la cual debe estar gestionada mediante un API Manager y un IDaaS.

## Instrucciones específicas

### Parte I: Documentación

Deberán aprovisionar y configurar componentes cloud, para integrarlos a los microservicios con Spring Boot que den solución al siguiente requerimiento:

* **Caso:** Una startup desea implementar un Sistema de Gestión de Reservas de Eventos con Tickets. El sistema deberá cumplir con los siguientes requisitos:

#### Requisitos:
* **API Gateway:** Todos los endpoints del aplicativo springboot deben estar registrados en el API Gateway y securitizados.
* **Azure AD:** Toda la autenticación del backend Spring Boot y del API Gateway debe estar integrada con Azure AD, de modo que cada llamada al backend requiera un token JWT válido para poder ser consumida.
* Deberán usar Docker para su desarrollo y deben tomar en consideración al momento de probar su desarrollo final cambiar las urls de las APIs de comunicación a las que genera el EC2 una vez que los hayan subido y puesto a funcionar en el mismo.

#### Endpoints REST:
El sistema debe tener securitizado el backend, mediante spring security, todos los endpoints:
* Generar tickets.
* Subir tickets a S3.
* Descargar tickets por usuario o evento.
* Modificar detalles del ticket.
* Eliminar tickets específicos.
* Reportar estadísticas de ventas y reservas por evento.

> **Importante**
> Las temáticas desarrolladas deben cumplir con las indicaciones entregadas por el o la docente de la asignatura.  
> Consulta al docente ante dudas.

Ten en cuenta los siguientes entregables al momento de realizar tu evaluación:
* Link con el repositorio del proyecto en GitHub.
* Zip o rar con la documentación en formato Word del paso a paso de la configuración hecha en el API Gateway en AWS Academy y en Azure AD en Azure incluyendo la evidencia de la ejecución en Postman.
* Comparte los links del repositorio en Git en el AVA al momento de adjuntar el archivo comprimido (.rar o .zip).

### Parte II: Presentación

Para la presentación de su proyecto deberán usar la herramienta de Teams, mostrando el correcto funcionamiento de sus microservicios, ejecución y pruebas mediante POSTMAN.

Es importante destacar que deben mostrar en tiempo real todas las funcionalidades requeridas del desarrollo donde se cumplan todos los requerimientos solicitados del caso.

#### Grabación
Para esto deberás generar una reunión en Teams con tu compañera (o), y hacer la presentación de lo realizado en la actividad.

Para acceder a Teams de videoconferencias descarga la guía de instalación de office si aún no lo has hecho. Esta guía está en la introducción de la semana.

Puedes revisar el siguiente link para conocer cómo gestionar una reunión con tu equipo en Teams:  
https://support.microsoft.com/es-es/office/unirse-a-la-reuni%C3%B3n-de-teams-078e9868-f1aa-4414-8bb9-ee88e9236ee4

Luego pega el link de la grabación donde se indica, para que tu docente pueda verlo.

## Recomendaciones

* Para finalizar la entrega de esta actividad deberás realizar una grabación en Teams con tu pareja de trabajo y mostrar lo realizado en la semana.
* Explicar lo que se visualiza en el video, que evidencie dominio de la temática y desarrollo de la actividad.
* Duración del video: mínimo 5 minutos y máximo 10 minutos.

---
*Reservados todos los derechos Fundación Instituto Profesional Duoc UC. No se permite copiar, reproducir, reeditar, descargar, publicar, emitir, difundir, de forma total o parcial la presente obra, ni su incorporación a un sistema informático, ni su transmisión en cualquier forma o por cualquier medio (electrónico, mecánico, fotocopia, grabación u otros) sin autorización previa y por escrito de Fundación Instituto Profesional Duoc UC La infracción de dichos derechos puede constituir un delito contra la propiedad intelectual.*