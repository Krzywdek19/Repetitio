#requires -Version 7.3
# Run in a separate pwsh process so Compose cannot inherit development settings.
param([ValidateRange(1024,65535)][int]$Port = 39199)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
$repo = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$name = 'repetitio-e2e-' + [Guid]::NewGuid().ToString('N')
$temp = (Resolve-Path -LiteralPath ([IO.Path]::GetTempPath())).Path
$work = Join-Path $temp $name
$previous = @{}
$started = $false
New-Item -ItemType Directory -Path $work | Out-Null
Push-Location $repo
try {
    Copy-Item -Path compose.yaml,.env.example,scripts,docker -Destination $work -Recurse
    $backend = New-Item -ItemType Directory -Path (Join-Path $work 'backend')
    Copy-Item -Path backend/src,backend/.mvn,backend/mvnw,backend/pom.xml,backend/Dockerfile,backend/.dockerignore -Destination $backend.FullName -Recurse
    Set-Location -LiteralPath $work
    & ./scripts/Initialize-LocalEnvironment.ps1
    $keys = @('VITE_API_ORIGIN', 'COMPOSE_FILE', 'COMPOSE_ENV_FILES')
    foreach ($line in Get-Content .env) {
        if ($line -match '^([A-Z_]+)=') { $keys += $Matches[1] }
    }
    foreach ($key in $keys) {
        $previous[$key] = [Environment]::GetEnvironmentVariable($key)
        [Environment]::SetEnvironmentVariable($key, [NullString]::Value)
    }
    $env:APP_PORT = "$Port"
    $env:VITE_API_ORIGIN = "http://localhost:$Port"
    docker compose -p $name -f compose.yaml config -q
    $started = $true
    docker compose -p $name -f compose.yaml up --build --wait --wait-timeout 180
    Set-Location -LiteralPath (Join-Path $repo 'frontend')
    npm run e2e
} finally {
    Pop-Location
    try {
        if ($started) {
            docker compose -p $name -f (Join-Path $work 'compose.yaml') down --volumes --rmi local
        }
    } finally {
        foreach ($key in $previous.Keys) {
            if ($null -ne $previous[$key]) { [Environment]::SetEnvironmentVariable($key, $previous[$key]) }
            else { [Environment]::SetEnvironmentVariable($key, [NullString]::Value) }
        }
        $resolved = (Resolve-Path -LiteralPath $work).Path
        if ($resolved -ne (Join-Path $temp $name) -or $name -notmatch '^repetitio-e2e-[a-f0-9]{32}$') {
            throw 'Unexpected temporary project path'
        }
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
}
