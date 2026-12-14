param(
    [string]$FrontendUrl = "http://localhost:3000",
    [string]$BackendUrl = "http://localhost:8080",
    [string]$AiUrl = "http://localhost:8000",
    [string]$Username = "engineer",
    [string]$Password = "HydroDemo!2026"
)

$ErrorActionPreference = "Stop"

Write-Host "Checking frontend $FrontendUrl"
$frontend = Invoke-WebRequest -Uri $FrontendUrl -UseBasicParsing -TimeoutSec 15
if ($frontend.StatusCode -ne 200) { throw "Frontend returned $($frontend.StatusCode)" }

Write-Host "Checking backend health"
$health = Invoke-RestMethod -Uri "$BackendUrl/actuator/health" -TimeoutSec 15
if ($health.status -ne "UP") { throw "Backend health is $($health.status)" }

Write-Host "Checking AI health"
$aiHealth = Invoke-RestMethod -Uri "$AiUrl/health" -TimeoutSec 15
if (-not $aiHealth) { throw "AI health response was empty" }

Write-Host "Checking login"
$login = Invoke-RestMethod -Method Post -Uri "$BackendUrl/api/auth/login" -ContentType "application/json" -Body (@{
    username = $Username
    password = $Password
} | ConvertTo-Json)
if (-not $login.token) { throw "Login did not return a token" }

Write-Host "Checking authenticated plant list"
$headers = @{ Authorization = "Bearer $($login.token)" }
$plants = Invoke-RestMethod -Uri "$BackendUrl/api/plants" -Headers $headers -TimeoutSec 15
if (-not $plants -or $plants.Count -lt 1) { throw "No plants returned" }

Write-Host "Smoke test passed for $($plants[0].name)"
