param(
    [string]$Maven = "C:\Users\bmani\AppData\Local\Temp\opencode\maven\apache-maven-3.9.9\bin\mvn.cmd",
    [string]$Python = "D:\python\python.exe",
    [string]$Npm = "D:\nodejs\npm.cmd"
)

$ErrorActionPreference = "Stop"
$root = Resolve-Path (Join-Path $PSScriptRoot "..")
Push-Location $root
try {
    Write-Host "== Backend tests =="
    & $Maven -B -f backend\pom.xml test
    if ($LASTEXITCODE -ne 0) { throw "Backend tests failed" }

    Write-Host "== AI service tests =="
    Push-Location ai-engine
    try {
        & $Python -m pytest tests -q
        if ($LASTEXITCODE -ne 0) { throw "AI tests failed" }
    }
    finally {
        Pop-Location
    }

    Write-Host "== Simulator syntax =="
    & $Python -m py_compile integrations\simulator\simulate.py
    if ($LASTEXITCODE -ne 0) { throw "Simulator syntax check failed" }

    Write-Host "== Frontend production build =="
    & $Npm --prefix frontend run build
    if ($LASTEXITCODE -ne 0) { throw "Frontend build failed" }

    Write-Host "== Compose validation =="
    docker compose config -q
    if ($LASTEXITCODE -ne 0) { throw "Compose validation failed" }

    Write-Host "All verification steps passed"
}
finally {
    Pop-Location
}


