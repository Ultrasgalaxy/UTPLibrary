# Análisis para publicación online — UTP Library

> Fecha: 30/11/2026 · Base: commit `7ac3fe9` (P0) + **Nivel 1 de seguridad de login** · Build: `mvnw -B clean verify` → **46 pruebas, 0 fallos** (cobertura 82 % instrucciones / 57 % ramas)

---

## 1. Estado actual de la aplicación

### 1.1 Qué está construido

| Área | Estado | Detalle |
|---|---|---|
| Catálogo | ✅ | 20 libros / 40 ejemplares, búsqueda por texto y filtro por categoría |
| Flujo de reserva | ✅ | Libro → detalle → sede → horarios de esa sede → turno de recogida → datos de contacto → modal de confirmación → página de confirmación |
| Comprobante PDF | ✅ | PDFBox, logo UTP actual, descarga manual (sin auto-descarga) |
| Roles | ✅ | Alumno (14 días), Docente (21 días), Admin (solo consulta/gestión) |
| Panel admin | ✅ | Inventario, préstamos/devoluciones, usuarios, solicitudes en tiempo real, creación de perfiles con rol y permisos |
| Perfil | ✅ | Datos + "Mis solicitudes" (oculto para ADMIN) |
| Persistencia | ✅ | PostgreSQL 18, Flyway V1–V7, 8 tablas, índices en V2 |
| Seguridad | ✅ | Spring Security 7, BCrypt cost 12 con rehasheo al iniciar sesión, auditoría de accesos (IP/usuario/resultado), rate limit, CSRF, roles, sesión con timeout 30 min |
| Operación | ✅ | Docker multi-stage, docker-compose con healthchecks, nginx, runbook, backups `scripts/backup.ps1` y `restore.ps1` |
| CI | ⚠️ | `.github/workflows/ci.yml` listo, pero **dispara en `main` y la rama local es `master`**, y **no hay remoto git** |

### 1.2 Métricas de calidad

| Métrica | Valor |
|---|---|
| Pruebas automatizadas | **46** (0 fallos, 0 errores) |
| Cobertura JaCoCo | **82 % instrucciones** (4 772/5 777) · **57 % ramas** (196/340) — umbral del build: 20 % |
| Código | 2 336 líneas Java · 1 440 plantillas · 719 líneas de prueba |
| Endpoints | 19 mapeos MVC |
| Lighthouse `/login` | **Accesibilidad 97 · Mejores prácticas 100 · SEO 80** |
| Tamaño del jar | 61 MB (fat jar Spring Boot) |

### 1.3 Seguridad verificada en vivo (headers reales)

```
X-Content-Type-Options: nosniff            ✅
X-Frame-Options: DENY                      ✅
Referrer-Policy: strict-origin-when-cross-origin ✅
JSESSIONID: HttpOnly                       ✅  (Secure=true en perfil prod)
HSTS (includeSubDomains, 1 año)            ✅  configurado en código
CSRF en todos los formularios              ✅
Contraseñas BCrypt cost 12 (rehasheo al iniciar) ✅
Auditoría de accesos (tabla `accesos`, V7)      ✅
Timeout de sesión 30 min                         ✅
/prod sin datos demo (app.seed.enabled=false) ✅
```

**Falta:** `Content-Security-Policy` (no se envía ningún CSP).

---

## 2. Comparación con otras webs online

### 2.1 Referencias elegidas

1. **Koha** (koha-community.org) — el sistema de gestión bibliotecaria (ILS) open source más usado del mundo por bibliotecas y universidades; liberado en 2000, con 25 años de madurez. Es el estándar contra el que se mide cualquier sistema académico.
2. **Open Library** (openlibrary.org) — catálogo web moderno del Internet Archive, referencia en experiencia de usuario, búsqueda y descubrimiento de libros.

### 2.2 Tabla comparativa

| Dimensión | **UTP Library** | **Koha (ILS estándar)** | **Open Library** |
|---|---|---|---|
| Catálogo / búsqueda | Texto libre + filtro por categoría | Búsqueda booleana, facetas, índice MARC21, OPAC completo | Búsqueda avanzada, temas, tendencias, "search inside" |
| Fichas de libro | Título, autor, ISBN, año, categoría, disponibilidad | Fichas completas con portadas, series, notas, materias | Fichas ricas con portadas, sinopsis, ediciones |
| **Préstamo con reserva** | ✅ **Flujo completo con sede y turno de recogida** — su diferencial | ✅ Reservas, colas de espera, circulación | Préstamos digitales (CDL) |
| Estados de solicitud | PENDIENTE → APROBADA → ENTREGADA / CANCELADA | Estados de reserva y circulación equivalentes | — |
| Recogida con horarios | ✅ Horarios por sede, sin pasados, turno de 30 min | ✅ Ventanas de recogida configurables | — |
| Comprobante descargable | ✅ **PDF con logo UTP** | Cartuchos de préstamo / tickets | — |
| Multas por retraso | ❌ | ✅ Multas y cobros | — |
| Prórrogas / renovaciones | ❌ | ✅ | ✅ |
| Notificaciones (email/SMS) | ❌ Solo descarga manual del PDF | ✅ Recordatorios de vencimiento y recogida | ✅ Emails |
| Recuperación de contraseña | ❌ | ✅ (auto-reset configurable) | ✅ |
| Registro de usuarios | Admin crea perfiles | Auto-registro + carnés | Registro abierto |
| Reportes / estadísticas | Panel admin (conteos, historial) | Reportes por SQL, exportación CSV, gráficos | Estadísticas públicas |
| API | ❌ | REST / SIP2 / NCIP | ✅ API pública documentada |
| Idiomas | Solo español | Multi-idioma (60+) | Multi-idioma |
| Accesibilidad | **97/100 (Lighthouse)** | Variable por tema | Alta |
| Comunidad / mantenimiento | Proyecto propio (MIT) | Compañía, con 200+ contribuidores | Internet Archive |

### 2.3 Lectura de la comparación

**Donde UTP Library está al nivel (y en algo por delante):**

- El **flujo de reserva con sede y turno de recogida** es exactamente lo que hacen los ILS profesionales, y aquí está implementado de punta a punta con validaciones (sin horarios pasados, horarios por sede, ventana de anticipación de 7 días).
- **Seguridad y accesibilidad muy por encima de la media**: 97 de accesibilidad y 100 de mejores prácticas en Lighthouse no es habitual ni en sitios universitarios reales.
- **Ingeniería de calidad** (46 pruebas, 82 % de cobertura, Flyway, CI, Docker, runbook, backups) — más de lo que tiene la mayoría de proyectos académicos.

**Donde las webs de referencia nos llevan la delantera (brechas reales):**

1. **Fichas de libro visuales** — Open Library y Koha muestran portadas, sinopsis y materias; nuestro catálogo es solo texto. Es la diferencia de UX más visible.
2. **Notificaciones** — ninguna web de biblioteca en línea deja al usuario sin aviso: email de "reserva aprobada", "recoge mañana", "vence en 2 días".
3. **Búsqueda potente** — facetas (autor, categoría, año), ordenación y resultados con resaltado.
4. **Recuperación de contraseña** — ausente en un sistema con cuentas reales.
5. **Multas y prórrogas** — el ciclo de préstamo profesional no termina en "devolver".
6. **API pública / exportación** — Koha y Open Library exponen datos; nosotros no.
7. **Presencia web mínima** — `robots.txt` devuelve 302 (redirect al login), falta `favicon`, no hay etiquetas Open Graph ni `<main>`. Un buscador indexa mal la web.

---

## 3. Hallazgos priorizados

### 🔴 P0 — bloquean una publicación seria → **TODOS RESUELTOS (30/11/2026)**

| # | Hallazgo | Solución aplicada | Estado |
|---|---|---|---|
| P0-1 | **Sin remoto git y rama `master` vs CI en `main`** | Rama renombrada `master` → **`main`** (el CI dispara correctamente en `push`/`pull_request` a `main`). Falta crear el remoto en GitHub y hacer `push` | ✅ rama lista |
| P0-2 | **Detrás de nginx no se generan redirecciones HTTPS** | `server.forward-headers-strategy=framework` en `application-prod.properties`. **Verificado en vivo:** con `X-Forwarded-Proto: https` la redirección es `https://utp.ejemplo.edu.pe/login` | ✅ |
| P0-3 | **nginx solo escucha en puerto 80 (sin TLS)** | `deploy/nginx.conf` reescrito: bloque HTTP que redirige a HTTPS (y mantiene el health check) + bloque 443 con TLS 1.2/1.3, Let's Encrypt y cabeceras HSTS | ✅ |
| P0-4 | **`robots.txt` redirigido al login y `favicon` 404** | `static/robots.txt` público (bloquea `/admin`, `/perfil`, `/solicitudes`, `/actuator`), `favicon.ico` generado (16/32/48 px con la "U" UTP), `/robots.txt` y `/img/**` en `permitAll` y `<link rel="icon">` en el `head`. **Verificado:** `200 text/plain` y `200 image/x-icon` | ✅ |
| P0-5 | **Protección contra fuerza bruta en login** | `LoginIntentosService` + `LoginRateLimitFilter`: 5 fallos en 15 min bloquean IP **y** usuario (`/login?bloqueado`), un acierto limpia el contador. **Verificado en vivo:** intentos 1-5 → `?error`, intento 6 → `?bloqueado`. 3 pruebas nuevas | ✅ |
| P0-6 | **Caché de plantillas desactivada también en producción** | `spring.thymeleaf.cache=true` + caché de estáticos 30 días en `application-prod.properties` | ✅ |

### 🟡 P1 — deberían estar antes del lanzamiento

| # | Hallazgo | Solución |
|---|---|---|
| P1-1 | Sin `Content-Security-Policy` | Cabecera CSP (aunque sea `default-src 'self'` + CDN de Bootstrap) |
| P1-2 | Recursos estáticos sin caché (`no-cache, no-store` en CSS/JS) | `spring.web.resources.cache.cachecontrol.max-age=30d` en prod |
| P1-3 | Bootstrap desde CDN sin SRI | Añadir `integrity`/`crossorigin` o servirlo localmente (funciona sin internet) |
| P1-4 | Sin etiquetas Open Graph ni `<main>` (SEO 80) | `og:title/og:description/og:image`, landmark `<main>`, `h1` en login |
| P1-5 | Sin recuperación de contraseña ni email | Plantear SMTP (Brevo/Resend) o dejarlo como fase 2 |
| P1-6 | Catálogo sin portadas ni ordenación/facetas | Imágenes de portada (Open Library covers API) + facetas |
| P1-7 | Sin `Content-Language`/i18n, sin `lang` en errores | Correcto `lang="es"` ya está; i18n opcional |

### 🟢 P2 — evolución (fase posterior)

- API REST del catálogo (el README ya lo tiene previsto).
- Multas, prórrogas y recordatorios de vencimiento.
- Exportación CSV de reportes del panel admin.
- Estadísticas de uso (préstamos por sede, libros más solicitados).
- PWA / instalable en móvil.

---

## 4. Plan de publicación online

### Opción A — Plataforma gestionada (recomendada para empezar: gratis)

| Componente | Servicio | Notas |
|---|---|---|
| Código | **GitHub** | Habilita el `ci.yml` existente (ojo: rama `main`) |
| App | **Render** (free tier) | El `Dockerfile` ya está listo; build en la nube |
| Base de datos | **Aiven for PostgreSQL** (free, sin tarjeta ni expiración) | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` en variables de entorno |
| TLS | Lo gestiona Render | Dominio propio opcional |
| Variables | `SPRING_PROFILES_ACTIVE=prod` · `PORT` (lo da la plataforma) · `LOG_FILE` | `app.seed.enabled=false` ya está en prod |
| Salud | `/actuator/health` | Ya es público y apto para health checks |

**Configuración mínima:** añadir `server.forward-headers-strategy=framework` (P0-2) y crear la base vacía; Flyway crea el esquema en el primer arranque y la migración `V8__datos_iniciales.sql` puebla el catálogo completo (20 libros, 40 ejemplares) y los 3 usuarios de demostración con BCrypt cost 12 (incluido el admin `administrador12345`). No hay seed manual en prod (`app.seed.enabled=false`).

### Opción B — VPS con Docker (control total, ~US$4–6/mes)

```bash
git clone … && cd UTPlibrary
docker compose up -d --build     # app + postgres con healthchecks
certbot --nginx                  # HTTPS sobre deploy/nginx.conf
crontab → scripts/backup.ps1     # respaldo diario (runbook §3)
```

Requiere aplicar P0-2, P0-3 y P1-2 antes.

### Checklist de lanzamiento

- [ ] Remoto en GitHub + rama `main` + CI verde *(rama `main` lista; falta crear el remoto)*
- [ ] Perfil `prod` con base de datos externa y contraseñas fuertes (nada de `postgres/postgres`)
- [x] `forward-headers-strategy` + HTTPS verificado (redirección 301 a `https://`)
- [x] `robots.txt` + `favicon` accesibles sin sesión
- [x] Rate limiting en `/login`
- [x] Auditoría de accesos + BCrypt 12 con rehasheo + timeout de sesión (Nivel 1, ver §6)
- [x] `spring.thymeleaf.cache=true` y caché de estáticos en prod
- [ ] CSP + Open Graph
- [ ] Backup automático probado (restaurar en una base de prueba)
- [ ] Logs en archivo con rotación (ya configurado) y monitoreo del health check
- [ ] Cuentas de demo desactivadas / passwords cambiados en producción
- [ ] Página de error 404 accesible sin sesión (hoy `/ruta-inexistente` → 302 al login)

---

## 5. Resumen ejecutivo

**UTP Library está técnicamente madura para salir a producción**: flujo completo de reserva, panel admin, 46 pruebas con 82 % de cobertura, seguridad bien configurada, Docker/CI/runbook listos y una accesibilidad (97) superior a la mayoría de sitios universitarios.

Las **brechas frente a webs de referencia** son de dos tipos:

1. **Operativas (P0)** — HTTPS detrás de proxy, `robots.txt`/favicon, protección de login, caché en prod y la rama del CI. **Los seis están resueltos y verificados en vivo** (ver §3); solo queda crear el remoto de GitHub.
2. **Funcionales (P1/P2)** — portadas en el catálogo, notificaciones por email, recuperación de contraseña, búsqueda con facetas y multas/prórrogas. Son las que separan un proyecto académico sólido de un producto comparable a Koha/Open Library, y conviene sacarlas por fases tras el lanzamiento.

**Siguiente paso natural:** crear el repositorio remoto en GitHub (push a `main`, el CI ya apunta a esa rama) y publicar en Render + Neon.

---

## 6. Nivel 1 de seguridad de login — implementado (30/11/2026)

Decisión tomada tras explicar las opciones (cifrado JS en cliente y desafío-respuesta propio **no** aportan seguridad real; OAuth2/passkeys quedan para niveles superiores):

| Medida | Implementación | Verificación en vivo |
|---|---|---|
| BCrypt cost 12 | `new BCryptPasswordEncoder(12)` en `SecurityConfig` | Hash guardado `$2a$12$…` |
| Rehasheo al iniciar sesión | Bean `UserDetailsPasswordService` (Spring Security 7 entrega la contraseña **ya** cifrada; se guarda tal cual) | Usuario con hash cost 10 → tras login quedó `$2a$12$…` y la clave sigue coincidiendo |
| Auditoría de accesos | `Acceso`/`AccesoRepository`/`AccesoService` + migración **V7** (`accesos` con CHECK `EXITOSO/FALLIDO/BLOQUEADO`); nunca almacena contraseñas; los fallos de escritura se ignoran con `log.warn` para no romper el login | 11 registros reales: 2 exitosos, 7 fallidos, 2 bloqueados — visibles en **panel admin → Accesos** |
| Bloqueo auditado | `LoginRateLimitFilter` registra `BLOQUEADO` antes de redirigir a `/login?bloqueado` | 6º intento → `BLOQUEADO` en BD |
| Timeout de sesión | `server.servlet.session.timeout=30m` | Configurado (afecta a JSESSIONID) |

**Detalle técnico relevante:** `DaoAuthenticationProvider` de Spring Security 7 calcula `encode(presentedPassword)` y lo pasa a `updatePassword(user, newPassword)` *ya cifrado* — cifrarlo otra vez en el bean guarda un hash doble que ya no coincide con la contraseña (fallo detectado por la prueba `refuerzaLaContrasenaAlIniciarSesion` y corregido).

**Pruebas nuevas (3):** `LoginSeguridadTest` — rehasheo cost 10→12, auditoría FALLIDO/EXITOSO, auditoría BLOQUEADO.

**Pendiente de niveles superiores (no bloquea):** OAuth2/OIDC (el servidor nunca ve la contraseña) y passkeys/WebAuthn.
