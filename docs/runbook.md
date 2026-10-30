# Runbook de UTP Library

## 1. Verificación rápida

```bash
curl -fsS http://localhost:8080/actuator/health
```

Respuesta esperada:

```json
{"groups":["liveness","readiness"],"status":"UP"}
```

Si el estado no es `UP`, revisar los logs y la conexión a PostgreSQL.

## 2. Logs

- **Desarrollo:** consola.
- **Producción:** archivo indicado por `LOG_FILE` (por defecto `logs/utp-library.log`), con rotación
  diaria y límite de 10 MB por archivo, 30 días de historial y 1 GB total.

Comandos útiles:

```bash
tail -f logs/utp-library.log
grep -i "error\|exception" logs/utp-library.log
```

## 3. Backup

Requisitos:

- `pg_dump` disponible en el PATH o en `C:\Program Files\PostgreSQL\18\bin`.
- Variable `PGPASSWORD` definida.

```powershell
$env:PGPASSWORD="tu_contrasena"
.\scripts\backup.ps1
```

El script crea `backups/utp_library-YYYYMMDD-HHmmss.dump` y elimina backups con más de 30 días.

## 4. Restauración

```powershell
$env:PGPASSWORD="tu_contrasena"
.\scripts\restore.ps1 -BackupFile ".\backups\utp_library-20261030-120000.dump"
```

> La restauración usa `--clean --if-exists`; reemplaza objetos existentes. Probar siempre sobre una
> base de prueba antes de ejecutarla en producción.

## 5. Problemas comunes

### La aplicación no conecta a PostgreSQL

- Verificar que el servicio esté activo.
- Revisar `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`.
- Comprobar el puerto `5432`.

### Flyway falla con “Validate failed”

- No editar migraciones ya aplicadas.
- Crear una nueva migración `V3__...sql`.
- Si la base existente no tiene historial, revisar `spring.flyway.baseline-on-migrate` y
  `spring.flyway.baseline-version`.

### Error 403 en `/admin`

- La cuenta debe tener rol `ADMIN`.
- Revisar la tabla `usuarios` y el valor de `tipo`.

### El puerto 8080 está ocupado

```powershell
Get-NetTCPConnection -LocalPort 8080 -State Listen
```

Detener el proceso que lo ocupa o cambiar `PORT`.

### Las pruebas fallan en CI

- Ejecutar `mvnw.cmd -B verify` localmente.
- Revisar el reporte `target/site/jacoco/index.html`.
- Confirmar que el perfil `test` esté activo.
