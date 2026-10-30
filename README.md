# UTP Library

Sistema web para la gestión de préstamos de recursos bibliográficos de una biblioteca universitaria.

## Qué es UTP Library

**UTP Library** es un proyecto universitario que busca centralizar y organizar el proceso de consulta,
solicitud, entrega y devolución de recursos bibliográficos. La plataforma estará orientada a tres tipos
de usuarios:

- **Alumno**
- **Docente**
- **Administrador**

Alumnos y docentes podrán consultar el catálogo y solicitar préstamos; el administrador podrá gestionar
el inventario, controlar los préstamos y supervisar los servicios de la biblioteca.

## Propósito del proyecto

El propósito de UTP Library es reemplazar el proceso manual y descentralizado de préstamo bibliográfico
por un sistema único, ordenado y accesible desde el navegador, que permita a la comunidad universitaria:

1. Consultar el catálogo bibliográfico.
2. Buscar un libro y revisar su disponibilidad.
3. Solicitar un préstamo.
4. Seleccionar fecha y horario para recoger el ejemplar.
5. Recibir el libro y devolverlo dentro del período establecido.

## Estado actual

El proyecto ya cuenta con **persistencia real en base de datos**. La aplicación está conectada a
**PostgreSQL** (local en desarrollo) y el catálogo y las estadísticas del panel de administración se
calculan desde los datos almacenados:

- Base de datos `utp_library` con **7 tablas** (categorias, libros, ejemplares, usuarios, solicitudes,
  prestamos, devoluciones).
- Entidades JPA y repositorios de Spring Data.
- Esquema versionado con **Flyway** (`src/main/resources/db/migration`).
- Datos demo sembrados automáticamente por `DataSeeder` solo cuando `app.seed.enabled=true` (perfil
  `dev`): 12 libros, **3 usuarios** (alumno, docente y administrador), solicitudes y préstamos.
- **Autenticación real con Spring Security** contra la base de datos: inicio de sesión obligatorio,
  contraseñas cifradas (BCrypt), sesión por usuario y control de acceso por roles. El panel de
  administración (`/admin/**`) solo es accesible para el usuario administrador.
- **Actuator** habilitado para health checks (`/actuator/health`).
- Pendiente para etapas posteriores: CRUD completo, API REST y despliegue público.

## Tecnologías utilizadas

| Tecnología    | Versión utilizada |
|---------------|-------------------|
| Java          | 25 (JDK 25 LTS)   |
| Spring Boot   | 4.1.1             |
| Maven         | 3.9.x (incluye wrapper `mvnw`) |
| Spring Data JPA + Hibernate | gestionado por Spring Boot |
| Spring Security | 7.1 (gestionado por Spring Boot) |
| Flyway        | gestionado por Spring Boot |
| PostgreSQL    | 18                |
| H2 (pruebas)  | gestionado por Spring Boot |
| Thymeleaf     | 3.1 (gestionado por Spring Boot) |
| Bootstrap     | 5.3.3 (vía CDN)   |
| Bootstrap Icons | 1.11.3 (vía CDN)  |
| HTML5 / CSS / JavaScript | —                  |

## Estructura del proyecto

```
UTPlibrary/
├── pom.xml
├── mvnw / mvnw.cmd          # Wrapper de Maven
├── run.bat                  # Arranque con doble clic (Windows)
├── Dockerfile               # Imagen de producción
├── docker-compose.yml       # App + PostgreSQL local
├── LICENSE
├── CHANGELOG.md
└── src/
    ├── main/
    │   ├── java/com/utp/library/
    │   │   ├── UtpLibraryApplication.java   # Clase principal de Spring Boot
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java      # Spring Security: roles, login, acceso por permisos
    │   │   ├── controller/                  # Controladores MVC
    │   │   │   ├── HomeController.java
    │   │   │   ├── CatalogController.java
    │   │   │   ├── LoginController.java
    │   │   │   └── AdminController.java
    │   │   ├── model/                       # Entidades JPA + DTO de vista
    │   │   │   ├── Book.java                # DTO de vista (catálogo / admin)
    │   │   │   ├── Categoria, Libro, Ejemplar, Usuario,
    │   │   │   │   Solicitud, Prestamo, Devolucion
    │   │   │   └── (enums) EjemplarEstado, UsuarioTipo, SolicitudEstado, PrestamoEstado
    │   │   ├── repository/                  # Repositorios Spring Data JPA
    │   │   └── service/
    │   │       ├── CatalogService.java      # Consulta a la base de datos
    │   │       └── DataSeeder.java          # Datos demo (siembra inicial)
    │   └── resources/
    │       ├── application.properties       # Configuración común
    │       ├── application-dev.properties   # PostgreSQL local (perfil dev)
    │       ├── application-test.properties  # H2 en memoria (perfil test)
    │       ├── application-prod.properties  # Variables de entorno (perfil prod)
    │       ├── db/migration/                # Migraciones Flyway
    │       ├── logback-spring.xml           # Logs de consola/archivo
    │       ├── static/
    │       │   ├── css/utp-library.css      # Estilos propios
    │       │   └── js/utp-library.js        # Interactividad (filtros, paneles)
    │       └── templates/                   # Plantillas Thymeleaf
    │           ├── index.html               # Página principal
    │           ├── catalog.html             # Catálogo
    │           ├── login.html               # Inicio de sesión
    │           ├── admin.html               # Panel de administración
    │           ├── error/                   # Páginas 403, 404 y 500
    │           └── fragments/layout.html    # Cabecera y pie compartidos
    └── test/
        └── java/com/utp/library/
            ├── UtpLibraryApplicationTests.java
            ├── service/CatalogServiceTest.java
            └── security/SecurityIntegrationTest.java
```

## Funcionalidades actuales

- **Página principal** (`/`): presentación de UTP Library, su propósito, los tres roles de usuario y
  el flujo futuro de un préstamo.
- **Catálogo** (`/catalog`): libros de demostración con título, autor, categoría, año, ISBN y
  disponibilidad; búsqueda por texto y filtro por categoría (en el cliente).
- **Inicio de sesión** (`/login`): formulario real conectado a la base de datos. Es la primera pantalla
  que ve un visitante. Al autenticarse redirige a `/admin` (administrador) o `/catalog` (alumno/docente).
  Las contraseñas se guardan cifradas con BCrypt.
- **Panel de administración** (`/admin`): resumen, libros, inventario, préstamos, devoluciones, usuarios
  y solicitudes con datos de la base. **Solo visible y accesible para el rol Administrador**; cualquier
  otro usuario recibe un error 403.
- **Health check** (`/actuator/health`): estado de la aplicación para Docker/Render.

### Cuentas de demostración

Las credenciales se validan contra los usuarios almacenados en `utp_library`:

| Rol          | Usuario (correo de ingreso) | Contraseña  |
|--------------|-----------------------------|-------------|
| Alumno       | `alumno12345`               | `alumno123` |
| Docente      | `docente12345`              | `docente123`|
| Administrador| `administrador12345`        | `admin123`  |

## Requisitos

- **JDK 25** instalado y configurado.
- **Maven 3.9.x** (opcional; el proyecto incluye el wrapper `mvnw`).
- **PostgreSQL 18** instalado y con el servicio en ejecución, y la base `utp_library` creada.
- Conexión a internet para descargar dependencias (primera ejecución) y los recursos de Bootstrap vía CDN.
- **Puerto `8080` disponible.**

## Configuración por perfiles

La aplicación usa tres perfiles:

| Perfil | Uso | Base de datos | Datos demo |
|---|---|---|---|
| `dev` | Desarrollo local | PostgreSQL local | Sí |
| `test` | Pruebas automatizadas | H2 en memoria | Sí |
| `prod` | Producción | PostgreSQL por variables de entorno | No |

### Variables de entorno

Crea un archivo `.env` en la raíz del proyecto (no se versiona) a partir de `.env.example`:

```properties
DB_URL=jdbc:postgresql://localhost:5432/utp_library
DB_USERNAME=postgres
DB_PASSWORD=tu_contrasena
SPRING_PROFILES_ACTIVE=dev
```

También puedes definirlas directamente en el entorno:

**Windows (PowerShell):**

```powershell
$env:DB_PASSWORD="tu_contrasena"
$env:SPRING_PROFILES_ACTIVE="dev"
```

**Linux / macOS:**

```bash
export DB_PASSWORD="tu_contrasena"
export SPRING_PROFILES_ACTIVE="dev"
```

Para producción, `application-prod.properties` exige `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`, y no
siembra datos demo.

## Guía de inicio rápido (ejecución local)

### 1. Obtener el proyecto

El proyecto se encuentra localmente en la carpeta `UTPlibrary`. Para trabajar con él:

```bash
cd UTPlibrary
```

### 2. Configurar la base de datos

Crea la base `utp_library` en PostgreSQL. Al arrancar, Flyway crea o actualiza el esquema y
`DataSeeder` siembra los datos demo si la base está vacía.

### 3. Ejecutar UTP Library

**Opción A (Windows, un solo clic):** haz doble clic sobre el archivo `run.bat` que se encuentra en la
carpeta del proyecto. La ventana permanecerá abierta mientras la aplicación esté activa.

**Opción B (desde una terminal):** dentro de la carpeta del proyecto:

**Windows:**

```bash
mvnw.cmd spring-boot:run
```

**Linux / macOS:**

```bash
./mvnw spring-boot:run
```

Alternativa si tienes Maven instalado globalmente:

```bash
mvn spring-boot:run
```

> **Importante:** no ejecutar `mvnw.cmd` sin argumentos (por ejemplo, haciendo doble clic).
> Sin `spring-boot:run`, Maven no sabe qué hacer y cierra la ventana de inmediato.

La primera ejecución descargará las dependencias del proyecto.

### 4. Acceder en el navegador

Abre el navegador en la siguiente dirección:

```
http://localhost:8080
```

### 5. Qué deberías ver

- La primera pantalla que verás es el **inicio de sesión** (`http://localhost:8080/login`). Usa las
  cuentas de demostración de la sección "Funcionalidades actuales".
- Según el rol entras a:
  - **Catálogo** (`/catalog`): lista de libros con filtros (alumno y docente).
  - **Panel Admin** (`/admin`): panel administrativo, exclusivo del rol Administrador.

### 6. Verificación

- Al entrar en `http://localhost:8080` se muestra **primero el login**; sin sesión no se puede ver
  catálogo ni panel. Las credenciales se validan contra la base `utp_library`.
- Con el administrador se accede a `/admin`; con alumno o docente, `/admin` devuelve **403** y ese
  enlace no aparece en la barra de navegación.
- El nombre **UTP Library** debe aparecer de forma consistente en la navegación, títulos y pie de página.
- El catálogo y las estadísticas del panel admin se muestran con datos reales de la base `utp_library`.
- Para la primera ejecución es necesario tener la base creada (ver sección 2.3 del informe).

## Pruebas

El perfil `test` usa H2 en memoria, por lo que las pruebas no necesitan PostgreSQL local:

```bash
mvnw.cmd test
```

Para generar el reporte de cobertura:

```bash
mvnw.cmd verify
```

El reporte queda en `target/site/jacoco/index.html`.

## Docker y Docker Compose

Para levantar la aplicación y PostgreSQL juntos:

```bash
docker compose up --build
```

La aplicación queda disponible en `http://localhost:8080`. El contenedor de PostgreSQL usa un volumen
persistente y un healthcheck; la aplicación espera a que la base esté lista.

Para construir solo la imagen:

```bash
docker build -t utp-library .
```

## Actuator

- `GET /actuator/health`: estado de la aplicación (público, útil para health checks).
- `GET /actuator/info`: información básica (público).
- El resto de endpoints de Actuator requiere rol `ADMIN`.

## Funcionalidades planificadas para etapas posteriores

- Registro de solicitudes de préstamo con fecha y horario de recogida (CRUD completo).
- Gestión completa de préstamos y devoluciones por parte del administrador.
- API REST para exponer el catálogo y el flujo de préstamos.
- Despliegue público en un hosting gratuito (p. ej. Render) con base de datos externa (p. ej. Neon).

## Documentación académica

La documentación completa del proyecto (8 capítulos) se encuentra en **`INFORME.md`**:

- **Capítulo 1 · Resumen del Proyecto**: nombre, descripción, problemática, objetivos, alcance, usuarios,
  funcionalidades, tecnologías y estado actual.
- **Capítulo 2 · Guía de Inicio Rápido**: prerrequisitos, obtención del proyecto, configuración,
  ejecución, acceso y verificación.
- **Capítulo 3 · Arquitectura del Sistema** (patrón MVC, capas y flujo de peticiones).
- **Capítulo 4 · Estructura del Proyecto**.
- **Capítulo 5 · Modelo de Datos** (ERD y 7 tablas).
- **Capítulo 6 · API y Endpoints**.
- **Capítulo 7 · Configuración**.
- **Capítulo 8 · Guías de Desarrollo**.

## Licencia

Este proyecto se distribuye bajo la licencia **MIT**. Consulta el archivo `LICENSE`.
