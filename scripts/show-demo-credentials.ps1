$ErrorActionPreference = 'Stop'
$envPath = Join-Path (Split-Path -Parent $PSScriptRoot) '.env'
if (-not (Test-Path -LiteralPath $envPath)) {
    throw 'The local .env file is missing. Run scripts/generate-local-credentials.ps1 first.'
}

$values = @{}
foreach ($line in [System.IO.File]::ReadAllLines($envPath)) {
    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') {
        $values[$matches[1]] = $matches[2]
    }
}
if ([string]::IsNullOrWhiteSpace($values['TRINITY_OPERATOR_USERNAME']) -or
    [string]::IsNullOrWhiteSpace($values['TRINITY_OPERATOR_PASSWORD'])) {
    throw 'Operator credentials are missing. Run scripts/generate-local-credentials.ps1 first.'
}

Write-Output "Operator: $($values['TRINITY_OPERATOR_USERNAME'])"
Write-Output "Password: $($values['TRINITY_OPERATOR_PASSWORD'])"
