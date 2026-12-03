$ErrorActionPreference = 'Stop'

if ($PSVersionTable.PSVersion.Major -ne 5 -or $PSVersionTable.PSVersion.Minor -ne 1) {
    throw 'This syntax check must run with Windows PowerShell 5.1.'
}

$repositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$powerShellPaths = @(& git -C $repositoryRoot ls-files --cached --others --exclude-standard -- '*.ps1' '*.psm1' '*.psd1')
if ($LASTEXITCODE -ne 0) {
    throw 'Unable to list PowerShell files from Git.'
}
if ($powerShellPaths.Count -eq 0) {
    throw 'No PowerShell files were found to parse.'
}

$diagnostics = New-Object 'System.Collections.Generic.List[string]'
foreach ($relativePath in $powerShellPaths) {
    $filePath = Join-Path $repositoryRoot $relativePath
    $tokens = $null
    $parseErrors = $null
    [System.Management.Automation.Language.Parser]::ParseFile(
        $filePath,
        [ref]$tokens,
        [ref]$parseErrors
    ) | Out-Null

    foreach ($parseError in $parseErrors) {
        $diagnostics.Add(('{0}:{1}: {2}' -f $relativePath, $parseError.Extent.StartLineNumber, $parseError.Message))
    }
}

if ($diagnostics.Count -gt 0) {
    foreach ($diagnostic in $diagnostics) {
        Write-Error -Message $diagnostic -ErrorAction Continue
    }
    throw "PowerShell parser found $($diagnostics.Count) error(s) in $($powerShellPaths.Count) file(s)."
}

Write-Output ("Windows PowerShell 5.1 syntax OK: parsed {0} file(s)." -f $powerShellPaths.Count)
