#Requires -Version 7
<#
.SYNOPSIS
    Deletes this project's local Postgres container and ALL its data, then creates an empty database
    from docker/initdb. For development only.

.EXAMPLE
    ./scripts/reset-db.ps1
    ./scripts/reset-db.ps1 -Backup   # save a dump to the temp folder first
    ./scripts/reset-db.ps1 -Yes      # don't ask for confirmation
#>
param(
    [switch]$Backup,
    [switch]$Yes
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$composeFile = Join-Path $PSScriptRoot '../docker-compose.yml'

function Invoke-Compose {
    docker compose -f $composeFile @args
    if ($LASTEXITCODE -ne 0) { throw "docker compose $($args[0]) failed" }
}

# Ask compose for the name: it depends on the folder or COMPOSE_PROJECT_NAME.
$volume = (Invoke-Compose config --format json | ConvertFrom-Json).volumes.postgres_data.name
if (-not $volume) { throw 'Could not find the postgres_data volume in docker-compose.yml' }

if (-not $Yes) {
    Write-Host "This permanently deletes the database in the Docker volume '$volume'." -ForegroundColor Yellow
    if ((Read-Host "Type 'yes' to continue") -ne 'yes') {
        Write-Host 'Cancelled, nothing was changed.'
        exit 1
    }
}

if ($Backup) {
    # Outside the repository, because a dump holds personal data and password hashes.
    $dump = Join-Path ([IO.Path]::GetTempPath()) "$volume-$(Get-Date -Format yyyyMMdd-HHmmss).dump"
    Invoke-Compose exec -T postgres sh -c 'pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /tmp/reset.dump'
    Invoke-Compose cp postgres:/tmp/reset.dump $dump
    Write-Host "Backup: $dump" -ForegroundColor Green
}

Invoke-Compose rm --stop --force postgres
if ((docker volume ls --quiet) -contains $volume) {
    docker volume rm $volume | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "Could not delete the volume '$volume'" }
}
Invoke-Compose up --detach postgres

# The container also "runs" after a failed init script, only with half of the schema, so wait for
# the message that all of them have finished.
Write-Host 'Creating the database...'
$deadline = (Get-Date).AddSeconds(90)
do {
    Start-Sleep -Seconds 1
    $log = (docker compose -f $composeFile logs --no-color postgres 2>&1) -join "`n"
    if ($log -match 'ERROR:|Skipping initialization' -or (Get-Date) -gt $deadline) {
        Write-Host $log
        throw 'The database was not created correctly, see the log above'
    }
} until ($log -match 'init process complete')

Write-Host 'The database is empty and ready.' -ForegroundColor Green
Write-Host "Restart the server: it prints a new one-time password for 'master' in its log."
