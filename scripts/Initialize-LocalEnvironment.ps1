$ErrorActionPreference = 'Stop'
$repositoryPath = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$environmentPath = Join-Path $repositoryPath '.env'
if (Test-Path -LiteralPath $environmentPath) {
    throw '.env already exists. This script never overwrites existing configuration.'
}
if (!(Test-Path -LiteralPath (Join-Path $repositoryPath 'secrets/jwt-private.pem'))) {
    & (Join-Path $PSScriptRoot 'New-DevelopmentKeys.ps1')
}
$template = Get-Content -LiteralPath (Join-Path $repositoryPath '.env.example') -Raw
$values = @{
    DB_USERNAME = 'repetitio_app'
    DB_MIGRATION_USERNAME = 'repetitio_migrator'
}
foreach ($setting in @('DB_PASSWORD', 'DB_ADMIN_PASSWORD', 'DB_MIGRATION_PASSWORD', 'REDIS_PASSWORD')) {
    $values[$setting] = [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(32)).ToLowerInvariant()
}
foreach ($setting in $values.Keys) {
    $template = [regex]::Replace($template, "(?m)^$setting=.*$", "$setting=$($values[$setting])")
}
[IO.File]::WriteAllText($environmentPath, $template)
Write-Output 'Created ignored local configuration with independent random secrets. Start with docker compose up --build -d.'
