# Changelog

Todos los cambios relevantes de este proyecto se documentan en este archivo.

El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/)
y el proyecto usa [Versionado Semántico](https://semver.org/lang/es/).

## [No publicado]

### Añadido

- Perfiles `dev`, `test` y `prod`.
- Migraciones Flyway para el esquema y los índices.
- Pruebas unitarias e integración con H2.
- Cobertura de código con JaCoCo.
- Actuator para health checks.
- Dockerfile, Docker Compose y pipeline de GitHub Actions.
- Páginas de error 403, 404 y 500.
- Licencia MIT.

### Cambiado

- Las credenciales de PostgreSQL se leen desde variables de entorno o un archivo `.env` local.
- El seeder de datos demo solo se ejecuta cuando `app.seed.enabled=true`.
- Las rutas de CSS y JavaScript usan `th:href`/`th:src` para respetar el context path.

### Corregido

- Se asignan solicitudes a los préstamos demo para evitar una relación huérfana.
- Se inicializan correctamente los tooltips de Bootstrap.

## [0.0.1-SNAPSHOT] - 2026-10-30

- Versión inicial con catálogo, login, panel de administración y persistencia PostgreSQL.
