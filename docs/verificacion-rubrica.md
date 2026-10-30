# Verificación de la rúbrica — UTP Library

Fecha de verificación: **2026-10-30**

## Comandos ejecutados

```bash
mvnw.cmd -B verify
```

Resultado:

- **10 pruebas ejecutadas, 0 fallos.**
- **JaCoCo:** reporte generado y umbral mínimo del 20 % cumplido.
- **BUILD SUCCESS.**

También se verificó manualmente:

- `/actuator/health` → `200` y `{"status":"UP"}`.
- `/login` → `200`.
- `/admin` sin sesión → `302` a `/login`.
- Login de administrador → `302` a `/admin`; `/admin` → `200`.
- Login de alumno → `302` a `/catalog`; `/admin` → `403`.
- Flyway baselinó la base existente y aplicó la migración de índices.
- Backup y restauración probados sobre una base temporal.

## Estado por punto

| Sección | Punto | Estado | Evidencia |
|---|---|---|---|
| 1 | Tecnologías utilizadas | ✅ Cumple | `pom.xml` y plantillas usan Spring Boot 4.1.1, Java 25, Thymeleaf, JPA, Security, Flyway, PostgreSQL y Bootstrap |
| 1 | Versión actual | ✅ Cumple | `0.0.1-SNAPSHOT`; jar generado correctamente |
| 2 | Prerrequisitos | ✅ Cumple | JDK 25.0.3, Maven 3.9.16 y wrapper `mvnw` |
| 2 | Repositorio clonable | ⚠️ Parcial | Repositorio Git local inicializado con dos commits; falta configurar el remoto |
| 2 | Configuración de base de datos y propiedades | ✅ Cumple | Perfiles `dev`, `test` y `prod`; conexión real a PostgreSQL 18.6 |
| 2 | Ejecución local | ✅ Cumple | `run.bat`, `mvnw spring-boot:run` y jar ejecutable verificados |
| 5 | Entidades principales | ✅ Cumple | 7 entidades JPA y 7 repositorios |
| 5 | Relaciones y cardinalidades | ✅ Cumple | Relaciones JPA y `Prestamo.solicitud` asignada en el seeder |
| 5 | Scripts SQL | ✅ Cumple | `V1__schema.sql` y `V2__indexes.sql` con Flyway |
| 6 | Endpoints web | ✅ Cumple | `/`, `/catalog`, `/login`, `/logout`, `/admin` y `/actuator/health` |
| 6 | API REST | ➖ No aplica | Declarada como trabajo futuro; no hay controladores REST |
| 7 | Configuración Spring Boot | ✅ Cumple | Puerto, perfiles, JPA, Flyway, errores y Actuator |
| 7 | Configuración de seguridad | ✅ Cumple | `SecurityConfig`, roles, login, logout, BCrypt y method security |
| 7 | Configuración de base de datos | ✅ Cumple | Datasource por perfil y migraciones Flyway |
| 7 | Perfiles Spring | ✅ Cumple | `application-dev.properties`, `application-test.properties` y `application-prod.properties` |
| 7 | Secretos externalizados | ✅ Cumple | `.env` local ignorado por Git; `.env.example` versionado; sin contraseñas en archivos versionados |
| 8 | Ejecución de pruebas | ✅ Cumple | `mvnw test` y `mvnw verify` funcionales |
| 8 | Construcción | ✅ Cumple | `mvnw package` y `mvnw verify` generan el jar |
| 9 | Autenticación | ✅ Cumple | Login contra tabla `usuarios`; probado con admin y alumno |
| 9 | Autorización | ✅ Cumple | `/admin/**` solo ADMIN; alumno recibe 403 |
| 9 | Hash de contraseñas | ✅ Cumple | `BCryptPasswordEncoder` |
| 9 | CSRF | ✅ Cumple | Formularios con `_csrf`; logout sin token devuelve 403 |
| 9 | Gestión de sesiones | ✅ Cumple | JSESSIONID, migración de sesión, logout invalida y limpia |
| 9 | Tokens | ➖ No aplica | Aplicación server-side con sesión; no se usa JWT |
| 9 | Endurecimiento adicional | ⚠️ Parcial | Headers, HSTS, cookies seguras y errores propios; faltan CSP estricta, rate limiting y HTTPS real |
| 10 | Plantillas Thymeleaf | ✅ Cumple | 4 vistas + fragmentos + páginas de error |
| 10 | Bootstrap y estilos | ✅ Cumple | Bootstrap 5.3.3, Icons y CSS propio |
| 10 | JavaScript | ✅ Cumple | Filtros, navegación admin, modal y tooltips |
| 11 | Pruebas unitarias | ✅ Cumple | `CatalogServiceTest` con 3 casos |
| 11 | Pruebas de integración | ✅ Cumple | `SecurityIntegrationTest` con 6 casos sobre H2 |
| 11 | Cobertura | ✅ Cumple | JaCoCo con reporte y umbral del 20 % |
| 12 | Servidor embebido | ✅ Cumple | Tomcat embebido y jar ejecutable |
| 12 | Configuración del servidor | ✅ Cumple | `server.port=${PORT:8080}` y forwarded headers |
| 12 | Servidor externo/Nginx | ✅ Cumple | `deploy/nginx.conf` de ejemplo; no desplegado |
| 12 | CI/CD | ✅ Cumple | `.github/workflows/ci.yml` con Java 25, `verify` y artefactos; pendiente ejecutarlo en un remoto |
| 13 | Logs | ✅ Cumple | `logback-spring.xml` con consola y archivo rotativo en prod |
| 13 | Monitoreo | ⚠️ Parcial | Actuator health/info; no se exponen métricas ni dashboards |
| 13 | Backup y restauración | ✅ Cumple | Scripts `backup.ps1`/`restore.ps1`; backup y restauración probados |
| 17 | Licencia | ✅ Cumple | `LICENSE` MIT y metadatos en `pom.xml` |

## Resumen

| Estado | Cantidad |
|---|---:|
| ✅ Cumple | 34 |
| ⚠️ Parcial | 3 |
| ➖ No aplica | 2 |
| ❌ No cumple | 0 |
| **Total** | **39** |

## Pendientes recomendados

1. Configurar un remoto Git y ejecutar el pipeline en GitHub Actions.
2. Añadir una CSP estricta y rate limiting en el login.
3. Exponer métricas de Actuator o integrar Prometheus/Grafana si se requiere monitoreo avanzado.
4. Ejecutar un despliegue real (Render/Neon o VPS con Nginx) y verificar HTTPS.
5. Subir el umbral de cobertura gradualmente (40–60 %).
