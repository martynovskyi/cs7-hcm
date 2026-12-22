# Creates a database migration for the server workspace. Pending migrations are applied by Flyway
# when the server starts, so there is no separate "up" step.
# Usage:
#   .\migrate.ps1 create add_document_table
$ErrorActionPreference = 'Stop'

if ($args.Count -ne 2 -or $args[0] -ne 'create' -or $args[1] -notmatch '^\w+$') {
    Write-Host "Usage: .\migrate.ps1 create <migration_name>   (letters, digits and _)" -ForegroundColor Red
    Write-Host "Pending migrations are applied automatically when the server starts."
    exit 1
}

$dir = Join-Path $PSScriptRoot 'server/src/main/resources/db/migration'
$file = Join-Path $dir ("V{0}__{1}.sql" -f (Get-Date).ToUniversalTime().ToString('yyyyMMddHHmmss'), $args[1])
New-Item -ItemType File -Path $file | Out-Null
Write-Host "Created $file" -ForegroundColor Green
