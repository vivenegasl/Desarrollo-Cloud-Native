# Semana 9

## Desarrollo Cloud Native

### Instrucciones Específicas

---

## Descripción de la actividad

En esta novena semana se llevará a cabo la Evaluación Final Transversal de esta asignatura, de manera grupal, mediante dos instancias.

Para la primera parte se deberá presentar la evidencia del producto desarrollado durante las tres experiencias. La evidencia del producto consiste en la explicación del proyecto utilizando almacenamiento Cloud, Identity as a Service, API Manager, uso de colas y despliegue del proyecto sobre la nube. El proyecto debe cumplir con los requisitos obligatorios establecidos, y entregarse como repositorio GIT que contenga el código fuente del desarrollo y la documentación generada con el paso a paso de la configuración del API Manager, Servicio de IDaaS y configuración de colas.

Para la segunda parte de la evaluación, se requerirá la presentación en video del caso desarrollado, junto con el diseño propuesto para resolverlo. Además, se deberá mostrar el sistema en funcionamiento, las integraciones entre frontend y backend con el IDaaS, el uso del almacenamiento Cloud, implementación y uso de colas para, finalmente, desplegar el aplicativo sobre una nube.

---

## Instrucciones específicas

A continuación, se detalla la documentación que deberán entregar, el formato de instrucciones específicas y los archivos de las imágenes solicitadas. Considerando todos los aportes solicitados en dos partes: la primera es la documentación y la segunda la presentación.

Sigue las recomendaciones sugeridas para cada uno de ellos:

### Parte I: Documentación

Deberán entregar en un archivo comprimido (`.rar` o `.zip`) la documentación creada.

El archivo comprimido deberá incluir el link al repositorio con el código fuente de la aplicación, que contendrá lo siguiente: los microservicios desarrollados en Java, los scripts de la base de datos Oracle, el código de las colas y el pipeline de despliegue en GitHub Actions. Además, deberá incluir un archivo Word con el paso a paso para la configuración de los siguientes servicios: Identity as a Service, API Manager y el servicio de colas.

* **Para la creación de los microservicios del backend se deben cumplir los siguientes aspectos:**
  * Deben ser desarrollados bajo el Framework Spring con Spring Boot.
  * Deberán cumplir con todos los requisitos de usuarios y devolver la información mediante APIs en formato JSON para los Endpoints.
* **Para la creación de las colas en RabittMQ se debe considerar lo siguiente:**
  * Los productores y consumidores deberán ser desarrollados en Java.
  * La cola RabittMQ deberá ser desplegada en un contenedor Docker.

#### Caso de estudio:

* **Requerimiento:** Se solicita el desarrollo de una plataforma para la venta de entradas a los eventos organizados por una empresa, donde se muestren y agreguen los eventos disponibles con su nombre, fecha y precio. A su vez, se requiere que el cliente pueda seleccionar un evento, elegir la cantidad de entradas y recibir un resumen con los detalles del evento, el número de entradas, el precio unitario y el total. El sistema deberá estar compuesto por varios microservicios backend, uso de colas, almacenamiento de archivos en la nube, manejo de autenticación mediante un IDaaS y gestión de los Endpoints mediante el uso de un API Manager.

* **Alcance del requerimiento:**

  * **Identity as a Service:** Se deberá configurar un aplicativo dentro de Azure para utilizar todos los servicios de autenticación tanto del frontend como del backend y el manejo de usuarios.
  * **Backend:**
    * El sistema deberá tener securitizado el backend mediante Spring Security.
    * El sistema deberá incluir, como mínimo, un microservicio BFF (Backend for Frontend), cuya función será orquestar las llamadas a las colas.
    * El sistema deberá contar, como mínimo, con 2 endpoints que llamen a una cola; una para producir un mensaje y la otra para consumir el mensaje.
    * El sistema deberá utilizar almacenamiento Cloud para alguna de sus funcionalidades.
  * **API Manager:**
    * Se sugiere que todos los Endpoints estén registrados en el API Manager.
  * **Despliegue del Aplicativo:**
    * El aplicativo deberá ser desplegado utilizando un pipeline de CD/CD sobre la nube.
    * Deberán utilizar Docker para el desarrollo. Al momento de probar el desarrollo final, tengan en cuenta cambiar las URLs de las APIs de comunicación por las que generen en la nube de AWS.

---

### Parte II: Presentación

Para la presentación de su proyecto deberán usar la herramienta de Teams, mostrando el correcto funcionamiento de sus microservicios, ejecución y pruebas mediante POSTMAN.

Es importante destacar que deben mostrar en tiempo real todas las funcionalidades requeridas del desarrollo donde se cumplan todos los requerimientos solicitados del caso.

#### Grabación

Para esto deberás generar una reunión en Teams con tu compañera (o), y hacer la presentación de lo realizado en la actividad.

Para acceder a Teams de videoconferencias descarga la guía de instalación de office si aún no lo has hecho. Esta guía está en la introducción de la semana.

Puedes revisar el siguiente link para conocer cómo gestionar una reunión en Teams: https://support.microsoft.com/es-es/office/unirse-a-la-reuni%C3%B3n-de-teams-078e9868-f1aa-4414-8bb9-ee88e9236ee4

Luego pega el link de la grabación donde se indica, para que tu docente pueda verlo.

---

## Importante

* Las temáticas desarrolladas deben cumplir con las indicaciones entregadas por el o la docente de la asignatura.
* Consulta al docente ante dudas.
* Ten en cuenta los siguientes entregables al momento de realizar tu evaluación:
  * Link con el repositorio del proyecto.
  * Zip o rar con la documentación.
  * Comparte los links del repositorio en Git y la grabación de la presentación en el AVA al momento de adjuntar el archivo comprimido (`.rar` o `.zip`).

---

> Reservados todos los derechos Fundación Instituto Profesional Duoc UC. No se permite copiar, reproducir, reeditar, descargar, publicar, emitir, difundir, de forma total o parcial la presente obra, ni su incorporación a un sistema informático, ni su transmisión en cualquier forma o por cualquier medio (electrónico, mecánico, fotocopia, grabación u otros) sin autorización previa y por escrito de Fundación Instituto Profesional Duoc UC. La infracción de dichos derechos puede constituir un delito contra la propiedad intelectual.