[CmdletBinding()]
param(
    [switch]$RotateDemoOperatorPassword
)

$ErrorActionPreference = 'Stop'
$envPath = Join-Path (Split-Path -Parent $PSScriptRoot) '.env'
$values = [ordered]@{}
$lines = @()

if (Test-Path -LiteralPath $envPath) {
    $lines = [System.IO.File]::ReadAllLines($envPath)
    foreach ($line in $lines) {
        if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') {
            $values[$matches[1]] = $matches[2]
        }
    }
}

$defaults = [ordered]@{
    POSTGRES_DB = 'banking_core'
    POSTGRES_ADMIN_USER = 'trinity_admin'
    POSTGRES_LEGACY_USER = 'banking_app'
    BANKING_APP_USER = 'banking_runtime'
    MIGRATION_DB_USER = 'banking_migrator'
    TRINITY_OPERATOR_USERNAME = 'trinity.operator'
    SESSION_COOKIE_SECURE = 'false'
    SESSION_TIMEOUT = '20m'
}

foreach ($key in $defaults.Keys) {
    if (-not $values.Contains($key) -or [string]::IsNullOrWhiteSpace($values[$key])) {
        $values[$key] = $defaults[$key]
    }
}

$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
foreach ($key in @('POSTGRES_ADMIN_PASSWORD', 'BANKING_APP_PASSWORD', 'BANKING_MIGRATOR_PASSWORD', 'TRINITY_OPERATOR_PASSWORD')) {
    $rotateOperatorPassword = $key -eq 'TRINITY_OPERATOR_PASSWORD' -and $RotateDemoOperatorPassword
    if ($rotateOperatorPassword -or -not $values.Contains($key) -or [string]::IsNullOrWhiteSpace($values[$key])) {
        $bytes = New-Object byte[] 32
        $rng.GetBytes($bytes)
        $values[$key] = ([BitConverter]::ToString($bytes)).Replace('-', '').ToLowerInvariant()
        [Array]::Clear($bytes, 0, $bytes.Length)
    }
}
$rng.Dispose()

$result = New-Object System.Collections.Generic.List[string]
$written = @{}
foreach ($line in $lines) {
    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=') {
        $key = $matches[1]
        if ($values.Contains($key)) {
            $result.Add("$key=$($values[$key])")
            $written[$key] = $true
            continue
        }
    }
    $result.Add($line)
}
foreach ($key in $values.Keys) {
    if (-not $written.ContainsKey($key)) {
        $result.Add("$key=$($values[$key])")
    }
}

$utf8NoBom = New-Object System.Text.UTF8Encoding -ArgumentList $false
[System.IO.File]::WriteAllLines($envPath, $result, $utf8NoBom)
Write-Output 'Local credentials are configured in the ignored .env file.'
if ($RotateDemoOperatorPassword) {
    Write-Output 'The demo operator password was rotated. Restart only the backend to invalidate active sessions.'
}
Write-Output 'Run scripts/show-demo-credentials.ps1 locally when you need the operator login.'
