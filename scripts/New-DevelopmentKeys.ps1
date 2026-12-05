param([string]$Directory = (Join-Path $PSScriptRoot '../secrets'))
$ErrorActionPreference = 'Stop'
$directoryPath = [IO.Path]::GetFullPath($Directory)
$privatePath = Join-Path $directoryPath 'jwt-private.pem'
$publicPath = Join-Path $directoryPath 'jwt-public.pem'
if ((Test-Path -LiteralPath $privatePath) -or (Test-Path -LiteralPath $publicPath)) {
    throw 'Key files already exist. Choose a new directory for intentional key rotation.'
}
[IO.Directory]::CreateDirectory($directoryPath) | Out-Null
$key = [Security.Cryptography.ECDsa]::Create([Security.Cryptography.ECCurve+NamedCurves]::nistP256)
try {
    [IO.File]::WriteAllText($privatePath, $key.ExportPkcs8PrivateKeyPem())
    [IO.File]::WriteAllText($publicPath, $key.ExportSubjectPublicKeyInfoPem())
} finally {
    $key.Dispose()
}
Write-Output "Development key files created in $directoryPath. Keep this directory private."
