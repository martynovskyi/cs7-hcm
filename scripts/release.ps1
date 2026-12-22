#Requires -Version 7
<#
.SYNOPSIS
    Cuts a release: bumps version.json, runs the CI checks, commits, tags vX.Y.Z and pushes.
    The pushed tag triggers .github/workflows/release.yml (GHCR image + GitHub release).

.EXAMPLE
    ./scripts/release.ps1 0.2.0
    ./scripts/release.ps1 0.2.0 -SkipChecks   # don't run lint and tests locally
    ./scripts/release.ps1 0.2.0 -NoPush       # commit and tag locally only
#>
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^\d+\.\d+\.\d+$')]
    [string]$Version,
    [switch]$SkipChecks,
    [switch]$NoPush,
    [switch]$Yes
)

$ErrorActionPreference = 'Stop'
$Root = Split-Path $PSScriptRoot -Parent
Set-Location $Root

$Tag = "v$Version"

function Invoke-Native([scriptblock]$Cmd) {
    & $Cmd
    if ($LASTEXITCODE -ne 0) { throw "'$Cmd' failed with exit code $LASTEXITCODE" }
}

# --- preconditions ---
$branch = git rev-parse --abbrev-ref HEAD
if ($branch -ne 'main') { throw "Releases are cut from main (current branch: $branch)" }
if (git status --porcelain) { throw 'Working tree is not clean; commit or stash first' }

Invoke-Native { git fetch --quiet --tags origin main }
$behind = git rev-list --count HEAD..origin/main
if ([int]$behind -gt 0) { throw "main is $behind commit(s) behind origin/main; pull first" }
if (git tag --list $Tag) { throw "Tag $Tag already exists" }

$versionFile = Join-Path $Root 'version.json'
$versionJson = Get-Content $versionFile -Raw
$current = ($versionJson | ConvertFrom-Json).version
if ([version]$Version -le [version]$current) {
    throw "New version $Version must be greater than the current $current"
}

# --- bump ---
Write-Host "Releasing $current -> $Version"
$updated = $versionJson -replace '("version"\s*:\s*")[^"]+', "`${1}$Version"
[IO.File]::WriteAllText($versionFile, $updated)

try {
    if (-not $SkipChecks) {
        Invoke-Native { npm --prefix client run lint }
        Invoke-Native { & "$Root/test-all.ps1" }
    }
} catch {
    git checkout -- version.json
    throw
}

Invoke-Native { git add version.json }
Invoke-Native { git commit --quiet -m "chore: release $Tag" }
Invoke-Native { git tag -a $Tag -m "Release $Tag" }
Write-Host "Created commit and tag $Tag." -ForegroundColor Green

if ($NoPush) {
    Write-Host "Not pushed. When ready: git push --atomic origin main $Tag"
    return
}

if (-not $Yes) {
    $answer = Read-Host "Push main and $Tag to origin? [y/N]"
    if ($answer -notmatch '^(y|yes)$') {
        Write-Host "Not pushed. When ready: git push --atomic origin main $Tag"
        return
    }
}
Invoke-Native { git push --atomic origin main $Tag }

$repo = (git remote get-url origin) -replace '^.*github\.com[:/]', '' -replace '\.git$', ''
Write-Host "Pushed. Follow the release at https://github.com/$repo/actions" -ForegroundColor Green
