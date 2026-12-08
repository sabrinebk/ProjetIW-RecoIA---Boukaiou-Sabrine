[CmdletBinding()]
param(
  [switch]$SkipAi,
  [switch]$SkipJava,
  [string]$DbUsername = "root",
  [string]$DbPassword = "",
  [string]$RecommendationDbName = "recommendation_db"
)
$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$Backend = Join-Path $Root "backend"
$ConfigRepo = Join-Path $Root "config-repo"
$SecretDir = Join-Path $env:LOCALAPPDATA "RecoIA"
$SecretFile = Join-Path $SecretDir "jwt-secret.txt"

if (-not (Test-Path $SecretFile)) {
  New-Item -ItemType Directory -Force -Path $SecretDir | Out-Null
  $bytes = New-Object byte[] 32
  $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
  try { $rng.GetBytes($bytes); $secret = [Convert]::ToBase64String($bytes) }
  finally { $rng.Dispose(); [Array]::Clear($bytes, 0, $bytes.Length) }
  Set-Content -Path $SecretFile -Value $secret -NoNewline
  $secret = $null
  Write-Host "JWT secret generated and stored outside the repository." -ForegroundColor Green
}
$env:RECOIA_JWT_SECRET = (Get-Content -Raw $SecretFile).Trim()
if ($env:RECOIA_JWT_SECRET.Length -ne 44) { throw "Invalid JWT secret in $SecretFile. Delete this file to regenerate it." }
$env:RECOIA_CONFIG_REPO = ($ConfigRepo -replace '\\', '/')
$env:DB_USERNAME = $DbUsername
$env:DB_PASSWORD = $DbPassword
$env:RECOIA_RECOMMENDATION_DB_URL = "jdbc:mysql://localhost:3308/$RecommendationDbName?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC"
$env:EUREKA_URL = "http://localhost:8761/eureka/"
Write-Host "Shared JWT secret loaded for every service." -ForegroundColor Green
Write-Host "Ensure MySQL is running on localhost:3308 before starting services. Each service has its own database URL." -ForegroundColor Yellow

function Start-RecoService([string]$Name, [string]$Folder) {
  $Path = Join-Path $Backend $Folder
  $Command = "Set-Location -LiteralPath '$Path'; .\mvnw.cmd spring-boot:run"
  Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoExit","-ExecutionPolicy","Bypass","-Command",$Command) -WorkingDirectory $Path
  Write-Host "Started terminal for $Name"
}
if (-not $SkipJava) {
  Start-RecoService "Discovery Server" "discoveryserver"
  Start-Sleep -Seconds 8
  Start-RecoService "Config Server" "configserver"
  $ready = $false
  for ($i=0; $i -lt 40; $i++) {
    try { Invoke-RestMethod "http://localhost:8888/actuator/health" -TimeoutSec 2 | Out-Null; $ready = $true; break } catch { Start-Sleep -Seconds 2 }
  }
  if (-not $ready) { Write-Warning "Config Server did not become healthy. Check its terminal before continuing." }
  else {
    foreach ($svc in @(
      @("User Service","userservice"),
      @("Book Service","bookservice"),
      @("Interaction Service","interactionservice"),
      @("Recommendation Service","recoservice"),
      @("Analytics Service","analyticsservice")
    )) { Start-RecoService $svc[0] $svc[1]; Start-Sleep -Seconds 2 }
    Start-Sleep -Seconds 4
    Start-RecoService "API Gateway" "apigateway"
  }
}
if (-not $SkipAi) {
  $Ai = Join-Path $Backend "aiservice"
  if (Get-Command python -ErrorAction SilentlyContinue) {
    $AiCommand = "Set-Location -LiteralPath '$Ai'; python -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload"
    Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoExit","-ExecutionPolicy","Bypass","-Command",$AiCommand) -WorkingDirectory $Ai
  } else { Write-Warning "Python not found; AI service skipped. Install requirements from backend/aiservice/requirements.txt." }
}
Write-Host "RecoIA startup sequence launched. Frontend: cd frontend; npm.cmd start" -ForegroundColor Cyan
