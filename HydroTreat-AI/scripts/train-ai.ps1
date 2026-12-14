param(
    [string]$Python = "D:\python\python.exe",
    [string]$Output = "models"
)

$ErrorActionPreference = "Stop"
$serviceDir = Resolve-Path (Join-Path $PSScriptRoot "..\ai-engine")
Push-Location $serviceDir
try {
    & $Python -m app.train --output $Output
    if ($LASTEXITCODE -ne 0) { throw "AI training failed with exit code $LASTEXITCODE" }
    & $Python -m pytest tests -q
    if ($LASTEXITCODE -ne 0) { throw "AI tests failed with exit code $LASTEXITCODE" }
}
finally {
    Pop-Location
}

