# =============================================================
# eBudget - Generation du package de deploiement Debian
# Usage : .\create-package.ps1
# =============================================================

param()
$ErrorActionPreference = "Stop"

$timestamp   = Get-Date -Format "yyyyMMdd_HHmmss"
$packageName = "ebudget-deploy-$timestamp"
$tmpDir      = Join-Path $env:TEMP $packageName
$archivePath = Join-Path (Get-Location) "$packageName.zip"

$backendDir  = Get-Location
$projectRoot = Split-Path $backendDir -Parent
$frontendDir = Join-Path $projectRoot "frontend"

Write-Host ""
Write-Host "==========================================" -ForegroundColor Green
Write-Host "  eBudget - Creation du package Debian   " -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Green

if (-not (Test-Path $frontendDir)) { Write-Error "Frontend introuvable : $frontendDir" }
if (-not (Test-Path ".env.production")) { Write-Error ".env.production introuvable. Creez-le d'abord." }

$tmpBackend  = Join-Path $tmpDir "backend"
$tmpFrontend = Join-Path $tmpDir "frontend"
New-Item -ItemType Directory -Force -Path $tmpBackend  | Out-Null
New-Item -ItemType Directory -Force -Path $tmpFrontend | Out-Null

Write-Host "Copie du backend..." -ForegroundColor Cyan
Copy-Item -Path "services" -Destination "$tmpBackend\" -Recurse -Force

$backendFiles = @(
    "docker-compose.prod.yml","init-databases.sql","deploy-debian.sh",
    "backup-database.sh","restore-database.sh","install-docker-debian.sh",
    "fix-flyway.sh",".env.production","pom.xml"
)
foreach ($f in $backendFiles) {
    if (Test-Path $f) { Copy-Item -Path $f -Destination "$tmpBackend\" -Force }
    else { Write-Warning "Optionnel manquant (ignore) : $f" }
}

Write-Host "Copie du frontend..." -ForegroundColor Cyan
$exclude = @("node_modules","dist",".angular")
Get-ChildItem -Path $frontendDir |
    Where-Object { $_.Name -notin $exclude } |
    ForEach-Object { Copy-Item -Path $_.FullName -Destination "$tmpFrontend\" -Recurse -Force }

Write-Host "Creation du guide DEPLOIEMENT.md..." -ForegroundColor Cyan
Set-Content -Path "$tmpDir\DEPLOIEMENT.md" -Encoding UTF8 -Value @"
# eBudget - Package de deploiement ($timestamp)

## Structure du package
    backend/    <- services Spring Boot + docker-compose.prod.yml
    frontend/   <- application Angular + Dockerfile + nginx.conf

## Etapes de deploiement sur Debian

### 1. Transferer le package
    scp $packageName.zip user@VOTRE_SERVEUR:/opt/

### 2. Sur le serveur
    sudo apt install unzip -y
    sudo unzip /opt/$packageName.zip -d /opt/ebudget
    cd /opt/ebudget/backend

    # Configurer
    cp .env.production .env
    nano .env   # Remplir IP_OU_DOMAINE, mots de passe, JWT_SECRET

    # Installer Docker si besoin
    sudo bash install-docker-debian.sh

    # Deployer
    sudo bash deploy-debian.sh

### 3. Options
    --fresh        reinstallation complete (efface les donnees)
    --skip-backup  sans sauvegarde prealable

## Ports
    80    Frontend Angular
    8222  API Gateway
    8761  Eureka Dashboard
    8888  Config Server
"@

Write-Host "Creation de l'archive..." -ForegroundColor Cyan
Compress-Archive -Path "$tmpDir\*" -DestinationPath $archivePath -Force
Remove-Item -Path $tmpDir -Recurse -Force

$sizeMB = "{0:N1} MB" -f ((Get-Item $archivePath).Length / 1MB)

Write-Host ""
Write-Host "==========================================" -ForegroundColor Green
Write-Host "Package cree : $packageName.zip ($sizeMB)" -ForegroundColor Yellow
Write-Host "==========================================" -ForegroundColor Green
Write-Host ""
Write-Host "Transferer sur le serveur :" -ForegroundColor Cyan
Write-Host "  scp $packageName.zip user@VOTRE_SERVEUR:/opt/" -ForegroundColor White
Write-Host ""
Write-Host "Sur le serveur :" -ForegroundColor Cyan
Write-Host "  sudo unzip $packageName.zip -d /opt/ebudget" -ForegroundColor White
Write-Host "  cd /opt/ebudget/backend" -ForegroundColor White
Write-Host "  cp .env.production .env && nano .env" -ForegroundColor White
Write-Host "  sudo bash deploy-debian.sh" -ForegroundColor White
Write-Host ""
