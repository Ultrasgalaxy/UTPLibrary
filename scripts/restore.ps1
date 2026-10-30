param(
    [Parameter(Mandatory = $true)]
    [string]$BackupFile,
    [string]$Database = "utp_library",
    [string]$DbUser = "postgres",
    [string]$DbHost = "localhost",
    [string]$DbPort = "5432"
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $BackupFile)) {
    throw "No existe el archivo de backup: $BackupFile"
}
if (-not $env:PGPASSWORD) {
    throw "Define PGPASSWORD antes de ejecutar la restauración."
}

$pgRestore = (Get-Command pg_restore -ErrorAction SilentlyContinue).Source
if (-not $pgRestore) {
    $pgRestore = "C:\Program Files\PostgreSQL\18\bin\pg_restore.exe"
}
if (-not (Test-Path $pgRestore)) {
    throw "No se encontró pg_restore. Instala PostgreSQL o agrega su carpeta bin al PATH."
}

Write-Warning "Esta operación reemplaza objetos existentes en la base '$Database'."
& $pgRestore --clean --if-exists -h $DbHost -p $DbPort -U $DbUser -d $Database $BackupFile
if ($LASTEXITCODE -ne 0) {
    throw "pg_restore falló con código $LASTEXITCODE."
}

Write-Output "Restauración completada desde: $BackupFile"
