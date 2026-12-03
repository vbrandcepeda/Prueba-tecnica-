$ErrorActionPreference = 'Stop'
$testRoot = Join-Path $env:TEMP ('trinity-credential-rotation-' + [guid]::NewGuid().ToString('N'))
$scriptsPath = Join-Path $testRoot 'scripts'
$envPath = Join-Path $testRoot '.env'
$scriptPath = Join-Path $scriptsPath 'generate-local-credentials.ps1'
$initialValues = @{
    POSTGRES_ADMIN_PASSWORD = 'admin-test-value'
    BANKING_APP_PASSWORD = 'app-test-value'
    BANKING_MIGRATOR_PASSWORD = 'migrator-test-value'
    TRINITY_OPERATOR_USERNAME = 'trinity.operator'
    TRINITY_OPERATOR_PASSWORD = 'old-operator-test-value'
}

try {
    New-Item -ItemType Directory -Path $scriptsPath -Force | Out-Null
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'generate-local-credentials.ps1') -Destination $scriptPath
    $initialValues.GetEnumerator() |
        Sort-Object Name |
        ForEach-Object { '{0}={1}' -f $_.Key, $_.Value } |
        Set-Content -LiteralPath $envPath -Encoding ASCII

    $output = (& $scriptPath -RotateDemoOperatorPassword 2>&1 | Out-String)
    if (-not $?) {
        throw 'Credential rotation script failed.'
    }

    $actualValues = @{}
    foreach ($line in [System.IO.File]::ReadAllLines($envPath)) {
        if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') {
            $actualValues[$matches[1]] = $matches[2]
        }
    }

    foreach ($key in $initialValues.Keys) {
        if ($key -ne 'TRINITY_OPERATOR_PASSWORD' -and $actualValues[$key] -cne $initialValues[$key]) {
            throw 'Credential rotation changed a non-operator setting.'
        }
    }
    if ($actualValues['TRINITY_OPERATOR_PASSWORD'] -ceq $initialValues['TRINITY_OPERATOR_PASSWORD'] -or
        $actualValues['TRINITY_OPERATOR_PASSWORD'] -notmatch '^[0-9a-f]{64}$') {
        throw 'Credential rotation did not generate a new strong operator password.'
    }
    if ($output.Contains($actualValues['TRINITY_OPERATOR_PASSWORD'])) {
        throw 'Credential rotation wrote the new password to command output.'
    }

    Write-Output 'Local operator credential rotation test passed without exposing values.'
}
finally {
    if (Test-Path -LiteralPath $testRoot) {
        Remove-Item -LiteralPath $testRoot -Recurse -Force
    }
}
