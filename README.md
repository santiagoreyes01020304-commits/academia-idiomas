# AcademiaIdiomas

Sistema web de gestión para academias de idiomas. Permite administrar estudiantes, profesores, cursos, inscripciones, pagos, calificaciones y aulas virtuales desde un solo lugar. Varias academias pueden usar la misma plataforma, y cada una trabaja con sus propios datos y con su propia suscripción.

Incluye **AptiaDoc**, un asistente con inteligencia artificial (Gemini u OpenAI) que responde preguntas sobre la información de la academia.

## Capturas de pantalla

> Las capturas muestran una academia de prueba con datos ficticios.

**Página pública de la plataforma**

![Página de inicio](docs/capturas/inicio.png)

**Panel de control del administrador**

![Panel de control](docs/capturas/dashboard.png)

| Inicio de sesión | Gestión de estudiantes |
| --- | --- |
| ![Inicio de sesión](docs/capturas/login.png) | ![Gestión de estudiantes](docs/capturas/estudiantes.png) |

| Asistente AptiaDoc AI | Reportes |
| --- | --- |
| ![AptiaDoc AI](docs/capturas/aptiadoc.png) | ![Reportes](docs/capturas/reportes.png) |

## Tecnologías

| Parte | Tecnología |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5 (Web, Data JPA, Security) |
| Seguridad | Autenticación con JWT (jjwt 0.12), roles y permisos |
| Base de datos | Microsoft SQL Server |
| Frontend | Angular 22, TypeScript |
| Pruebas | Postman (34 peticiones con verificaciones automáticas) y scripts SQL |
| Publicación | Azure App Service + Azure SQL Database |

## Funcionalidades

- **Inicio de sesión y registro** con JWT, recuperación de contraseña y control de acceso por roles.
- **Roles:** Administrador, Secretaría, Profesor y Estudiante. Cada rol ve solo los módulos que le corresponden.
- **Gestión académica:** idiomas, niveles, cursos, profesores y sus especialidades, estudiantes y candidatos con evaluación de ingreso.
- **Inscripciones y pagos**, con conceptos y métodos de pago configurables.
- **Seguimiento:** asistencia, tareas, evaluaciones y calificaciones.
- **Aulas virtuales y materiales** de cada curso.
- **Portal del estudiante** y **mensajería** interna.
- **Reportes** y un panel (dashboard) con indicadores.
- **Varias academias en una plataforma (SaaS):** cada academia tiene sus datos separados y una suscripción.
- **Auditoría** de las acciones realizadas en el sistema.
- **AptiaDoc:** asistente con IA y control del consumo mensual.

## Estructura del proyecto

```
AcademiaIdiomas/
├── src/main/java/com/academia/academiaidiomas/
│   ├── config/        Seguridad, filtro JWT y configuración
│   ├── controller/    API REST (/api/...)
│   ├── dto/           Objetos de entrada y salida de la API
│   ├── exception/     Manejo global de errores
│   ├── model/         Entidades JPA
│   ├── repository/    Acceso a datos
│   ├── security/      Clases de apoyo de seguridad
│   └── service/       Lógica de negocio
├── src/main/resources/
│   ├── application.properties         Configuración local
│   └── application-nube.properties    Configuración para Azure (perfil "nube")
├── frontend/          Aplicación Angular
├── pruebas/           Datos de prueba SQL y colección de Postman
├── herramientas/      Scripts de publicación en Azure y utilidades
└── pom.xml
```

## Cómo ejecutarlo en local

### Requisitos

- JDK 21
- Microsoft SQL Server, con una base de datos llamada `AcademiaIdiomasDB`
- Node.js y npm (para el frontend)

### 1. Backend

1. Copia `application-local.properties.example` como `application-local.properties` (en la raíz del proyecto) y escribe el usuario y la contraseña de tu SQL Server. Ese archivo está en `.gitignore`, así que tus credenciales nunca se suben al repositorio. También puedes usar las variables de entorno `DB_URL`, `DB_USER` y `DB_PASSWORD`.
2. Ejecuta la clase `AcademiaIdiomasApplication` desde IntelliJ, o en una terminal:

   ```bash
   ./mvnw spring-boot:run
   ```

   En Windows: `mvnw.cmd spring-boot:run`

3. La API queda disponible en `http://localhost:8080/api`. Las tablas se crean solas al arrancar (`ddl-auto=update`).

> Si no defines `JWT_SECRET`, el backend genera una clave aleatoria al arrancar. Funciona para desarrollo, pero las sesiones se cierran cada vez que reinicias el servidor.

### 2. Frontend

```bash
cd frontend
npm install
npm start
```

Abre `http://localhost:4200`. Las llamadas a `/api` se redirigen al backend gracias a `proxy.conf.json`.

## Pruebas

La carpeta [`pruebas`](pruebas/LEEME.md) contiene:

- Scripts SQL que crean academias, usuarios y datos de prueba.
- Una colección y un entorno de Postman con 34 peticiones y sus verificaciones automáticas (pruebas funcionales, de seguridad y de aislamiento entre academias).

Los pasos están explicados en [`pruebas/LEEME.md`](pruebas/LEEME.md).

## Publicación en Azure

El perfil `nube` (`SPRING_PROFILES_ACTIVE=nube`) lee la configuración desde variables de entorno, así que las credenciales no se escriben en el código:

| Variable | Uso |
| --- | --- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a Azure SQL Database |
| `JWT_SECRET` | Clave para firmar los tokens (mínimo 32 caracteres) |
| `APP_ORIGENES` | Orígenes permitidos para CORS |
| `GEMINI_API_KEY` / `OPENAI_API_KEY` | Clave del proveedor de IA para AptiaDoc |
| `PORT` | Puerto del servidor (por defecto 8080) |

Los scripts de `herramientas/` automatizan la publicación en Azure (`publicar_azure.ps1`, `publicar_actualizacion.ps1`), la copia de datos locales a Azure SQL (`copiar_datos_azure.ps1` + `MigrarDatos.java`), la consulta de registros (`ver_logs_azure.ps1`) y la configuración de las claves de IA en el equipo (`configurar_gemini.ps1`, `configurar_openai.ps1`).

## Seguridad

- Contraseñas guardadas con BCrypt.
- Autenticación sin estado con JWT y autorización por roles y permisos.
- Los datos de cada academia están aislados del resto.
- Ninguna credencial está escrita en el código: todas se leen de variables de entorno o de un archivo local excluido de Git.

## Autor

[santiagoreyes01020304-commits](https://github.com/santiagoreyes01020304-commits)

## Licencia

© 2026 santiagoreyes01020304-commits. **Todos los derechos reservados.**

Este código se publica solo para que pueda consultarse como parte de mi portafolio. No está permitido copiarlo, modificarlo, distribuirlo ni usarlo, total o parcialmente, sin mi permiso por escrito. Consulta el archivo [LICENSE](LICENSE).
