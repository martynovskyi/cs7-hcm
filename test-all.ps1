# Runs the test suites for both workspaces (server and client) and reports a combined result.
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot

$workspaces = @('server', 'client')
$failed = @()

foreach ($workspace in $workspaces) {
    Write-Host "`n=== Running tests: $workspace ===" -ForegroundColor Cyan
    Push-Location (Join-Path $root $workspace)
    try {
        if ($workspace -eq 'server') { .\gradlew.bat test } else { npm test }
        if ($LASTEXITCODE -ne 0) {
            $failed += $workspace
        }
    } finally {
        Pop-Location
    }
}

Write-Host ""
if ($failed.Count -eq 0) {
    Write-Host "All workspace test suites passed." -ForegroundColor Green
    exit 0
} else {
    Write-Host "Test suites failed: $($failed -join ', ')" -ForegroundColor Red
    exit 1
}
