# UTP Library — Informe del proyecto

> Documento académico del proyecto **UTP Library**: sistema web para la gestión de préstamos de
> recursos bibliográficos de una biblioteca universitaria.

---

## Índice

1. [Resumen del Proyecto](#capitulo-1--resumen-del-proyecto)
2. [Guía de Inicio Rápido](#capitulo-2--guia-de-inicio-rapido)
3. [Arquitectura del Sistema](#capitulo-3--arquitectura-del-sistema)
4. [Estructura del Proyecto](#capitulo-4--estructura-del-proyecto)
5. [Modelo de Datos](#capitulo-5--modelo-de-datos)
6. [API y Endpoints](#capitulo-6--api-y-endpoints)
7. [Configuración](#capitulo-7--configuracion)
8. [Guías de Desarrollo](#capitulo-8--guias-de-desarrollo)

---

## Capítulo 1 · Resumen del Proyecto

### 1.1 Nombre

**UTP Library**

### 1.2 Descripción

UTP Library es un sistema web que busca centralizar y organizar el proceso de consulta, solicitud,
entrega y devolución de recursos bibliográficos de una biblioteca universitaria, reemplazando el proceso
manual y descentralizado actual por una plataforma única y accesible desde el navegador.

### 1.3 Problemática

- Registro manual de solicitudes y préstamos, propenso a errores.
- Sin visibilidad centralizada de disponibilidad de los ejemplares.
- Procesos dispersos y sin trazabilidad para el administrador.

### 1.4 Objetivo

Brindar a la comunidad universitaria una plataforma única que permita:

1. Consultar el catálogo bibliográfico.
2. Buscar un libro y revisar su disponibilidad.
3. Solicitar un préstamo.
4. Seleccionar fecha y horario para recoger el ejemplar.
5. Recibir el libro y devolverlo dentro del período establecido.
6. Al administrador, gestionar inventario, préstamos, devoluciones, usuarios y solicitudes.

### 1.5 Usuarios

| Rol | Descripción |
|-----|-------------|
| **Alumno** | Consulta el catálogo y solicita préstamos. |
| **Docente** | Consulta el catálogo y solicita préstamos. |
| **Administrador** | Gestiona inventario, préstamos, devoluciones, usuarios y solicitudes. |

### 1.6 Funcionalidades actuales

- Página principal con presentación del sistema y roles.
- Catálogo con búsqueda por texto y filtro por categoría, y disponibilidad calculada desde la base de datos.
- **Autenticación real con Spring Security** contra la base de datos: inicio de sesión obligatorio,
  contraseñas cifradas (BCrypt) y sesión por usuario.
- **Control de acceso por roles**: el panel de administración (`/admin/**`) solo es accesible para el
  rol **Administrador**; alumno y docente acceden al catálogo.
- Panel de administración con estadísticas reales calculadas desde la base de datos.
- Persistencia real en **PostgreSQL** con datos demo sembrados automáticamente.

### 1.7 Tecnologías

| Tecnología | Versión |
|------------|---------|
| Java | 25 (JDK 25 LTS) |
| Spring Boot | 4.1.1 |
| Maven | 3.9.x (incluye wrapper `mvnw`) |
| Spring Data JPA + Hibernate | gestionado por Spring Boot |
| Spring Security | 7.1 (gestionado por Spring Boot) |
| PostgreSQL | 18 |
| Thymeleaf | 3.1 (gestionado por Spring Boot) |
| Bootstrap | 5.3.3 (vía CDN) |
| Bootstrap Icons | 1.11.3 (vía CDN) |
| HTML5 / CSS / JavaScript | — |

### 1.8 Estado actual

El proyecto ya cuenta con **persistencia real en base de datos** y **autenticación funcional**:

- Base `utp_library` con 7 tablas.
- Entidades JPA y repositorios Spring Data.
- Datos demo sembrados (12 libros, 3 usuarios —alumno, docente y administrador—, solicitudes y préstamos).
- Inicio de sesión obligatorio validado contra la base de datos (BCrypt); `/admin/**` restringido al rol Administrador.
- Pendiente para etapas posteriores: CRUD completo, API REST y despliegue público.

---

## Capítulo 2 · Guía de Inicio Rápido

### 2.1 Prerrequisitos

- **JDK 25** instalado y configurado.
- **Maven 3.9.x** o el wrapper `mvnw` incluido.
- **PostgreSQL 18** instalado y con el servicio en ejecución.
- Puerto **8080** disponible.
- Conexión a internet (dependencias en primera ejecución y CDN de Bootstrap).

### 2.2 Obtener el proyecto

El proyecto se encuentra localmente en la carpeta `UTPlibrary`:

```bash
cd UTPlibrary
```

### 2.3 Preparar la base de datos

1. Crea la base de datos (una sola vez). En **pgAdmin** (Query Tool) o vía `psql`:

   ```sql
   CREATE DATABASE utp_library;
   ```

2. La conexión se define en `src/main/resources/application-dev.properties`
   (usuario, contraseña y URL `jdbc:postgresql://localhost:5432/utp_library`).
3. Al arrancar, la aplicación crea las tablas automáticamente (`ddl-auto=update`) y, si están vacías,
   las llena con los datos demo.

### 2.4 Ejecutar la aplicación

**Opción A (Windows, un clic):** doble clic sobre `run.bat`.

**Opción B (terminal):**

```bash
mvnw.cmd spring-boot:run          # Windows
./mvnw spring-boot:run            # Linux / macOS
mvn spring-boot:run               # si Maven está instalado globalmente
```

> No ejecutar `mvnw.cmd` sin argumentos, ya que sale sin hacer nada.

### 2.5 Acceder

```
http://localhost:8080
```

Rutas principales:

- `/`       — Página principal (requiere sesión)
- `/catalog`— Catálogo de libros (alumno y docente)
- `/admin`  — Panel de administración (**solo rol Administrador**)
- `/login`  — Inicio de sesión (valida contra la base de datos)

> Al entrar en `http://localhost:8080` la primera pantalla es el **login** (acceso anónimo redirige a
> `/login`). Tras autenticarse: administrador → `/admin`; alumno/docente → `/catalog`.

### 2.6 Verificación

- Las rutas públicas (login, CSS/JS) cargan sin errores; catálogo y panel requieren sesión.
- Con el administrador se accede al panel admin con estadísticas reales de la base de datos
  (libros, usuarios, préstamos activos, solicitudes pendientes, préstamos del mes y devoluciones del mes).
- Con alumno o docente, `/admin` devuelve **403** y el enlace "Panel Admin" no aparece en la navegación.
- La clave incorrecta devuelve el mensaje de error en `/login?error`.
- En pgAdmin se ven las 7 tablas de `utp_library` con datos, y en `usuarios`, el campo `contrasena` cifrado.

---

## Capítulo 3 · Arquitectura del Sistema

### 3.1 Patrón general

Aplicación **MVC** (Modelo–Vista–Controlador) construida con **Spring Boot** y **Thymeleaf**:

- **Modelo**: entidades JPA (`model`) que se persisten con Spring Data JPA; el DTO `Book` sirve a las vistas.
- **Vista**: plantillas Thymeleaf en `templates/` + recursos estáticos (`css`, `js`).
- **Controlador**: clases `@Controller` que atienden las peticiones y preparan el modelo para la vista.
- **Seguridad**: `SecurityConfig` (Spring Security) define login por formulario, cifrado BCrypt, roles
  y el acceso por tipo de usuario.

### 3.2 Capas

| Capa | Responsabilidad | Ubicación |
|------|-----------------|-----------|
| Presentación | Plantillas HTML/Thymeleaf y estáticos | `templates/`, `static/` |
| Web | Controladores MVC | `controller/` |
| Seguridad | Autenticación, sesión y autorización por roles | `config/SecurityConfig.java` |
| Servicios | Lógica de negocio y carga de datos | `service/` |
| Datos | Repositorios Spring Data JPA + PostgreSQL | `repository/`, base `utp_library` |
| Entidades | Modelo JPA persistente | `model/` |

### 3.3 Flujo de una petición (autenticada)

```
Navegador
   │  POST /login (usuario + contraseña)
   ▼
SecurityConfig  ──►  UserDetailsService  ──►  UsuarioRepository (PostgreSQL)
   │                  (valida usuario/correo + hash BCrypt, asigna rol ROLE_ALUMNO/
   │                   ROLE_DOCENTE/ROLE_ADMIN)
   ▼
Sesión iniciada (JSESSIONID)  ⇒  redirect /catalog o /admin según el rol

Navegador
   │  GET /admin  (sesión)
   ▼
SecurityFilterChain  ──►  ¿Rol ADMIN?  ──►  sí: AdminController ──► admin.html
   │                                            no: HTTP 403
   ▼
CatalogController / CatalogService ──► LibroRepository + EjemplarRepository ──► PostgreSQL
```

- `CatalogService` consulta los libros, calcula la disponibilidad (si existe al menos un ejemplar
  `DISPONIBLE`) y devuelve una lista del DTO `Book` para la vista.
- `AdminController` calcula sus estadísticas con consultas de conteo de los repositorios.

### 3.4 Inicio de sesión y control de acceso

- El visitante anónimo es redirigido a `/login` (única vista pública junto con CSS/JS y el error).
- `UserDetailsService` carga el usuario desde `usuarios` por su correo de ingreso y comprueba la contraseña contra
  el hash BCrypt cifrado en la columna `contrasena`.
- Reglas de autorización:
  - `/login`, `/css/**`, `/js/**`, `/error` → **públicos**.
  - `/` y `/catalog` → **autenticados**.
  - `/admin/**` → **solo rol `ROLE_ADMIN`** (cualquier otro rol o anónimo recibe 403 o redirección al login).
- Al terminar, `POST /logout` invalida la sesión y devuelve al login.

### 3.5 Inicio de la aplicación

`UtpLibraryApplication` (anotado `@SpringBootApplication`) configura el contexto y, al arrancar,
`DataSeeder` inserta los datos demo si la tabla `libros` está vacía (incluidas las contraseñas de los
3 usuarios cifradas con BCrypt).

---

## Capítulo 4 · Estructura del Proyecto

```
UTPlibrary/
├── pom.xml                          # Dependencias y build (Spring Boot parent 4.1.1)
├── mvnw / mvnw.cmd                  # Wrapper de Maven
├── run.bat                          # Arranque con doble clic (Windows)
├── README.md                        # Documentación principal
├── INFORME.md                       # Este documento (8 capítulos)
├── GUION-PRESENTACION.md            # Guion para la presentación
└── src/
    ├── main/
    │   ├── java/com/utp/library/
    │   │   ├── UtpLibraryApplication.java      # Punto de entrada de Spring Boot
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java         # Spring Security: login, BCrypt, roles y rutas
    │   │   ├── controller/                     # Controladores MVC
    │   │   │   ├── HomeController.java
    │   │   │   ├── CatalogController.java
    │   │   │   ├── LoginController.java
    │   │   │   └── AdminController.java
    │   │   ├── model/                          # Entidades JPA + DTO de vista
    │   │   │   ├── Book.java                   # DTO de vista (catálogo / admin)
    │   │   │   ├── Categoria.java
    │   │   │   ├── Libro.java
    │   │   │   ├── Ejemplar.java
    │   │   │   ├── Usuario.java
    │   │   │   ├── Solicitud.java
    │   │   │   ├── Prestamo.java
    │   │   │   ├── Devolucion.java
    │   │   │   ├── EjemplarEstado.java         # DISPONIBLE, PRESTADO
    │   │   │   ├── UsuarioTipo.java            # ALUMNO, DOCENTE, ADMIN
    │   │   │   ├── SolicitudEstado.java        # PENDIENTE, APROBADA, CANCELADA, ENTREGADA
    │   │   │   └── PrestamoEstado.java         # ACTIVO, ATRASADO, DEVUELTO
    │   │   ├── repository/                     # Repositorios Spring Data JPA
    │   │   │   ├── LibroRepository.java
    │   │   │   ├── EjemplarRepository.java
    │   │   │   ├── UsuarioRepository.java
    │   │   │   ├── CategoriaRepository.java
    │   │   │   ├── SolicitudRepository.java
    │   │   │   ├── PrestamoRepository.java
    │   │   │   └── DevolucionRepository.java
    │   │   └── service/
    │   │       ├── CatalogService.java         # Consulta libros y disponibilidad desde BD
    │   │       └── DataSeeder.java             # Siembra los datos demo al arrancar
    │   └── resources/
    │       ├── application.properties          # Configuración común (puerto, JPA, perfil)
    │       ├── application-dev.properties      # Conexión a PostgreSQL local (perfil dev)
    │       ├── static/
    │       │   ├── css/utp-library.css         # Estilos propios (identidad UTP)
    │       │   └── js/utp-library.js           # Interactividad en el cliente
    │       └── templates/                      # Vistas Thymeleaf
    │           ├── index.html
    │           ├── catalog.html
    │           ├── login.html
    │           ├── admin.html
    │           └── fragments/layout.html       # Cabecera, navegación y pie compartidos
    └── test/
        └── java/com/utp/library/
            └── UtpLibraryApplicationTests.java # Prueba de contexto (Smoke test)
```

### 4.1 Convenciones de nomenclatura

- Clases en **PascalCase**; controladores terminan en `Controller`; servicios en `Service`.
- Repositorios por entidad terminan en `Repository`.
- Entidades en español (castellano): `Libro`, `Usuario`, `Solicitud`, `Prestamo`, etc.
- Rutas web en minúsculas (`/catalog`, `/admin`, `/login`).
- Enums cuyo nombre describe su dominio (`UsuarioTipo`) con constantes en MAYÚSCULAS.
- Plantillas con el mismo nombre de su ruta (`catalog.html` → `/catalog`).

---

## Capítulo 5 · Modelo de Datos

### 5.1 Diagrama entidad-relación

```mermaid
erDiagram
    Categoria ||--o{ Libro : "agrupa"
    Libro    ||--o{ Ejemplar : "tiene"
    Usuario  ||--o{ Solicitud : "realiza"
    Ejemplar ||--o{ Solicitud : "solicitado"
    Usuario  ||--o{ Prestamo : "recibe"
    Ejemplar ||--o{ Prestamo : "prestado"
    Solicitud ||--o| Prestamo : "genera"
    Prestamo ||--o| Devolucion : "genera"
```

### 5.2 Tablas (7)

| Tabla | Columnas |
|-------|----------|
| `categorias` | `id` PK, `nombre` (único) |
| `libros` | `id` PK, `codigo` (único), `titulo`, `autor`, `isbn` (único), `anio`, `categoria_id` FK |
| `ejemplares` | `id` PK, `codigo` (único), `estado` (DISPONIBLE/PRESTADO), `libro_id` FK |
| `usuarios` | `id` PK, `codigo` (único), `nombre`, `correo` (único), `contrasena` (hash BCrypt), `tipo` (ALUMNO/DOCENTE/ADMIN) |
| `solicitudes` | `id` PK, `codigo` (único), `usuario_id` FK, `ejemplar_id` FK, `fecha_solicitud`, `fecha_recogida`, `estado` |
| `prestamos` | `id` PK, `codigo` (único), `solicitud_id` FK (1:1), `usuario_id` FK, `ejemplar_id` FK, `fecha_prestamo`, `fecha_devolucion_prevista`, `fecha_devolucion_real`, `estado` |
| `devoluciones` | `id` PK, `prestamo_id` FK (1:1), `fecha_devolucion` |

### 5.3 Cardinalidades

- `categorias` 1 ── n `libros`
- `libros` 1 ── n `ejemplares`
- `usuarios` 1 ── n `solicitudes`; `ejemplares` 1 ── n `solicitudes`
- `usuarios` 1 ── n `prestamos`; `ejemplares` 1 ── n `prestamos`
- `solicitudes` 1 ── 1 `prestamos`
- `prestamos` 1 ── 1 `devoluciones`

### 5.4 Enums (almacenados como texto)

| Enum | Valores |
|------|---------|
| `EjemplarEstado` | DISPONIBLE, PRESTADO |
| `UsuarioTipo` | ALUMNO, DOCENTE, ADMIN |
| `SolicitudEstado` | PENDIENTE, APROBADA, CANCELADA, ENTREGADA |
| `PrestamoEstado` | ACTIVO, ATRASADO, DEVUELTO |

### 5.5 Detalle clave

- La **disponibilidad** de un libro se deriva de sus ejemplares: está disponible si al menos uno está
  `DISPONIBLE`. No hay un campo `available` en la tabla; se calcula en `CatalogService`.
- Identificadores públicos legibles (códigos) además del id numérico: `B-001`, `U-001`, `S-1001`, `P-1042`.
- Las tablas se crean automáticamente con `spring.jpa.hibernate.ddl-auto=update` (PostgreSQL).

---

## Capítulo 6 · API y Endpoints

### 6.1 Endpoints web (actuales)

| Método | Ruta | Controlador | Vista | Descripción |
|--------|------|-------------|-------|-------------|
| GET | `/` | `HomeController` | `index.html` | Página principal (requiere sesión) |
| GET | `/catalog` | `CatalogController` | `catalog.html` | Catálogo de libros (alumno/docente) |
| GET | `/login` | `LoginController` | `login.html` | Formulario de inicio de sesión (público) |
| POST | `/login` | Spring Security | — | Procesa usuario + contraseña contra la BD; redirige a `/admin` (ADMIN) o `/catalog` |
| POST | `/logout` | Spring Security | — | Cierra la sesión y vuelve a `/login?logout` |
| GET | `/admin` | `AdminController` | `admin.html` | Panel de administración (**solo rol ADMIN**) |

| Método | Ruta | Acceso |
|--------|------|--------|
| GET/POST | `/login` | Público (también CSS/JS y `/error`) |
| GET | `/`, `/catalog` | Autenticado |
| GET/POST | `/admin/**` | Solo `ROLE_ADMIN` (otros: 403) |

Recursos estáticos:

| Ruta | Tipo |
|------|------|
| `/css/utp-library.css` | Hoja de estilos |
| `/js/utp-library.js` | Script del cliente |

### 6.2 API REST (planificada)

Endpoints propuestos para etapas futuras (respuestas en JSON):

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/api/books` | Lista todos los libros del catálogo |
| GET | `/api/books/{id}` | Detalle de un libro |
| GET | `/api/books?search=&category=` | Búsqueda y filtro por categoría |
| GET | `/api/loans` | Préstamos activos |
| POST | `/api/loans` | Crear un préstamo |
| PUT | `/api/loans/{id}/return` | Registrar una devolución |
| GET | `/api/users` | Lista de usuarios |
| POST | `/api/users` | Registrar un usuario |
| GET | `/api/requests` | Solicitudes de préstamo |

---

## Capítulo 7 · Configuración

### 7.1 `src/main/resources/application.properties`

```properties
spring.application.name=UTP Library
spring.thymeleaf.cache=false
server.port=${PORT:8080}
spring.profiles.active=${SPRING_PROFILES_ACTIVE:dev}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

| Clave | Efecto |
|-------|--------|
| `spring.application.name` | Nombre de la aplicación. |
| `spring.thymeleaf.cache=false` | Recompila plantillas en desarrollo (adecuado para dev). |
| `server.port=${PORT:8080}` | Usa la variable `PORT` del entorno (hosting) o 8080 en local. |
| `spring.profiles.active=${SPRING_PROFILES_ACTIVE:dev}` | Perfil activo: `dev` por defecto o el definido por el entorno. |
| `spring.jpa.hibernate.ddl-auto=update` | Crea/actualiza las tablas según las entidades. |
| `spring.jpa.open-in-view=false` | Evita abrir la sesión de BD durante el renderizado de la vista. |

### 7.2 `application-dev.properties` (perfil `dev`)

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/utp_library
spring.datasource.username=postgres
spring.datasource.password=********
spring.jpa.show-sql=true
```

> La contraseña se define localmente y no debe publicarse en repositorios.

### 7.3 Perfiles

- **`dev`** (por defecto): PostgreSQL local (`localhost:5432/utp_library`).
- **`prod`** (futuro, p. ej. Render + Neon): las credenciales se inyectarían por variables de entorno:

  ```properties
  spring.datasource.url=${SPRING_DATASOURCE_URL}
  spring.datasource.username=${SPRING_DATASOURCE_USERNAME}
  spring.datasource.password=${SPRING_DATASOURCE_PASSWORD}
  ```

### 7.4 Seguridad y credenciales de demostración

La autenticación está configurada en `config/SecurityConfig.java`: login por formulario, cifrado **BCrypt**
de contraseñas, `UserDetailsService` que valida contra la tabla `usuarios` (por correo de ingreso) y asignación del
rol a partir de `Usuario.tipo` (`ROLE_ALUMNO`, `ROLE_DOCENTE`, `ROLE_ADMIN`). Las contraseñas se
siembran cifradas mediante `DataSeeder`:

| Rol | Usuario (correo de ingreso) | Contraseña |
|-----|-----------------------------|------------|
| Alumno | alumno12345 | `alumno123` |
| Docente | docente12345 | `docente123` |
| Administrador | administrador12345 | `admin123` |

### 7.5 Configuraciones pendientes (etapas futuras)

- **Perfil `prod`** y despliegue con variables de entorno.
- **API REST** y validación con Bean Validation.

---

## Capítulo 8 · Guías de Desarrollo

### 8.1 Estándares de codificación

- Java 25, Spring Boot 4.1.1, Maven 3.9.x.
- Sin código muerto ni comentarios superfluos; nombres descriptivos.
- Entidades y repositorios en español para el dominio (los accesores en inglés estándar de JavaBean).
- Las plantillas Thymeleaf separan presentación y lógica; las consultas de negocio viven en `service/`.

### 8.2 Compilar y probar

- **Compilar:** `mvn -B -DskipTests package` → genera `target/utp-library-0.0.1-SNAPSHOT.jar`.
- **Ejecutar pruebas:** `mvn test` (valida el contexto de Spring con H2/BD configurada).
- **Ejecutar local:** `run.bat`, `mvnw.cmd spring-boot:run` o `mvn spring-boot:run`.

### 8.3 Cómo funciona la siembra de datos

`DataSeeder` (implementa `CommandLineRunner`) inserta los datos demo solo si `libros` está vacía:
8 categorías, 12 libros con 2 ejemplares, **3 usuarios** (Alumno, Docente, Administrador),
7 solicitudes pendientes y 6 préstamos (2 devueltos).

### 8.4 Despliegue futuro (guía breve)

1. Subir el proyecto a un repositorio Git (GitHub).
2. Crear cuenta en **Render** y **Neon** (PostgreSQL en la nube).
3. En Render: *New → Web Service* con:
   - **Build:** `./mvnw -B -DskipTests clean package`
   - **Start:** `java -jar target/utp-library-0.0.1-SNAPSHOT.jar`
   - **Variables:** `SPRING_PROFILES_ACTIVE=prod`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`.
4. Render entrega la URL pública (`https://utp-library.onrender.com`).

### 8.5 Buenas prácticas observadas

- Credenciales fuera del código de producción (variables de entorno).
- `ddl-auto` solo para desarrollo; para producción usar migraciones controladas (Flyway/Liquibase).
- Prueba de humo (`contextLoads`) garantiza que el contexto de Spring arranca.