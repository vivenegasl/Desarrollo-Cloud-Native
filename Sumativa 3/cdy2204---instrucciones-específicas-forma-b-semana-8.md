# Semana 8

## Desarrollo Cloud Native (CDY2204)

### Instrucciones Específicas

---

## Descripción de la actividad

En esta octava semana se realizará una actividad sumativa de manera grupal llamada **"Desarrollando sistema asíncrono con la utilización de colas"**, donde deberán continuar el caso de la actividad sumativa de la Experiencia 1 y 2, y trabajar con dos (2) servicios de colas y con un (1) componente que transmita mensajes en ambas colas.

Toma en cuenta que, como parte de esta actividad, deberás desarrollar el backend securitizado en su código a partir de un caso planteado, el cual deberá ser gestionado mediante un API Manager y un IDaaS.

---

## Instrucciones específicas

### Parte I: Documentación

Deberán aprovisionar y configurar componentes Cloud, para integrarlos a los microservicios con Spring Boot que den solución al siguiente requerimiento:

* **Caso:** Un startup desea implementar un Sistema de Gestión de Reservas de Eventos con Tickets. El sistema deberá cumplir con los siguientes requisitos:
  * **Para la creación de las colas en RabittMQ se debe considerar lo siguiente:**
    * Los productores y consumidores deberán ser desarrollados en Java.
    * La cola RabittMQ deberá ser desplegada en un contenedor Docker.
  * **API Gateway:** todos los endpoints del aplicativo Spring Boot deben estar registrados en el API Gateway y securitizados.
  * **Azure AD B2C:** toda la autenticación del backend Spring Boot y del API Gateway, deben estar integrados con Azure AD. Además, deben crear 2 roles, uno que permita solo usar el endpoint de descargar tickets y el otro que permita el uso del resto de endpoints.
  * Deberán usar Docker para su desarrollo y deben tomar en consideración al momento de probar su desarrollo final cambiar las URLs de las APIs de comunicación a las que genera el EC2 una vez que los hayan subido y puesto a funcionar en el mismo.
  * El sistema debe tener securitizado el backend mediante Spring Security todo los endpoints.
  * Todo el sistema de ticket deberá ser modificado para enviar los datos a la cola 1, en caso de fallar este ticket debe ser enviado a la cola 2, la cual tendrá almacenado todos los mensajes con errores.
  * Se tendrá un endpoint adicional que consumirá los mensajes que se encuentren en la cola 1, y éste los guardará en la base de datos Oracle Cloud en una tabla distinta a la usada en las sumativas anteriores.

#### Endpoints REST:

* Generar tickets.
* Subir tickets a S3.
* Descargar tickets por usuario o evento.
* Modificar detalles del ticket.
* Eliminar tickets específicos.
* Reportar estadísticas de ventas y reservas por evento.

#### Importante:

* Las temáticas desarrolladas deben cumplir con las indicaciones entregadas por el o la docente de la asignatura.
* Consulta al docente ante dudas.
* Ten en cuenta los siguientes entregables al momento de realizar la evaluación:
  * Link con el repositorio del proyecto en GitHub.
  * Zip o rar con la documentación en formato Word del paso a paso de la configuración hecha en el API Gateway en AWS Academy, y en Azure AD B2C en Azure incluyendo la evidencia de la ejecución en Postman.
  * Comparte los links del repositorio en Git en el AVA al momento de adjuntar el archivo comprimido (`.rar` o `.zip`).

---

### Parte II: Presentación

Para la presentación de su proyecto deberán usar la herramienta de Teams, mostrando el correcto funcionamiento de sus microservicios, ejecución y pruebas mediante POSTMAN.

Es importante destacar que deben mostrar en tiempo real todas las funcionalidades requeridas del desarrollo donde se cumplan todos los requerimientos solicitados del caso.

#### Grabación

Para esto deberás generar una reunión en Teams con tu compañera o compañero de grupo y hacer la presentación de lo realizado en la actividad.

Para acceder a Teams de videoconferencias descarga la guía de instalación de office, si aún no lo has hecho. Esta guía está en la introducción de la semana.

Puedes revisar el siguiente link para conocer cómo gestionar una reunión en Teams: https://support.microsoft.com/es-es/office/unirse-a-la-reuni%C3%B3n-de-teams-078e9868-f1aa-4414-8bb9-ee88e9236ee4

Luego pega el link de la grabación donde se indica, para que tu docente pueda verlo.

#### Recomendaciones

* Para finalizar la entrega de esta actividad deberás realizar una grabación en Teams con tu compañera o compañero de trabajo y mostrar lo realizado en la semana.
* Explicar lo que se visualiza en el video, que evidencie dominio de la temática y desarrollo de la actividad.
* **Duración del video:** mínimo 5 minutos y máximo 10 minutos.

---

> Reservados todos los derechos Fundación Instituto Profesional Duoc UC. No se permite copiar, reproducir, reeditar, descargar, publicar, emitir, difundir, de forma total o parcial la presente obra, ni su incorporación a un sistema informático, ni su transmisión en cualquier forma o por cualquier medio (electrónico, mecánico, fotocopia, grabación u otros) sin autorización previa y por escrito de Fundación Instituto Profesional Duoc UC. La infracción de dichos derechos puede constituir un delito contra la propiedad intelectual.