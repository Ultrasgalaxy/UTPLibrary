param(
    [string]$Database = "utp_library",
    [string]$DbUser = "postgres",
    [string]$DbHost = "localhost",
    [string]$DbPort = "5432",
    [string]$OutputDir = (Join-Path $PSScriptRoot "..\backups"),
    [int]$RetentionDays = 30
)

$ErrorActionPreference = "Stop"

if (-not $env:PGPASSWORD) {
    throw "Define PGPASSWORD antes de ejecutar el backup."
}

$pgDump = (Get-Command pg_dump -ErrorAction SilentlyContinue).Source
if (-not $pgDump) {
    $pgDump = "C:\Program Files\PostgreSQL\18\bin\pg_dump.exe"
}
if (-not (Test-Path $pgDump)) {
    throw "No se encontró pg_dump. Instala PostgreSQL o agrega su carpeta bin al PATH."
}

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backupFile = Join-Path $OutputDir "utp_library-$timestamp.dump"

& $pgDump -h $DbHost -p $DbPort -U $DbUser -d $Database -Fc -f $backupFile
if ($LASTEXITCODE -ne 0) {
    throw "pg_dump falló con código $LASTEXITCODE."
}

Get-ChildItem -Path $OutputDir -Filter "*.dump" |
    Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-$RetentionDays) } |
    Remove-Item -Force

Write-Output "Backup creado: $backupFile"
