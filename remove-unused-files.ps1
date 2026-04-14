# Script pour supprimer les fichiers inutiles et en double

Write-Host "==========================================" -ForegroundColor Green
Write-Host "Suppression des fichiers inutiles" -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Green

$filesRemoved = 0

# 1. Supprimer les anciennes archives
Write-Host "Suppression des anciennes archives..." -ForegroundColor Cyan
if (Test-Path "ebudget-backend.tar.gz") {
    Remove-Item "ebudget-backend.tar.gz" -Force
    Write-Host "  Supprime: ebudget-backend.tar.gz" -ForegroundColor Yellow
    $filesRemoved++
}

# 2. Supprimer les scripts de deploiement en double (garder les plus simples)
Write-Host "Suppression des scripts en double..." -ForegroundColor Cyan
if (Test-Path "create-deployment-package.ps1") {
    Remove-Item "create-deployment-package.ps1" -Force
    Write-Host "  Supprime: create-deployment-package.ps1 (garder create-package.ps1)" -ForegroundColor Yellow
    $filesRemoved++
}
if (Test-Path "create-deployment-package.sh") {
    Remove-Item "create-deployment-package.sh" -Force
    Write-Host "  Supprime: create-deployment-package.sh (garder create-package.ps1)" -ForegroundColor Yellow
    $filesRemoved++
}

# 3. Supprimer l'ancien dossier services/user (remplace par user-service)
Write-Host "Suppression de l'ancien service user..." -ForegroundColor Cyan
if (Test-Path "services/user") {
    Remove-Item "services/user" -Recurse -Force
    Write-Host "  Supprime: services/user/ (remplace par user-service)" -ForegroundColor Yellow
    $filesRemoved++
}

# 4. Supprimer les fichiers de documentation en double
Write-Host "Suppression des documentations en double..." -ForegroundColor Cyan

# Garder DEPLOYMENT_GUIDE_DEBIAN.md, supprimer GUIDE_DEPLOIEMENT_DEBIAN.md
if (Test-Path "GUIDE_DEPLOIEMENT_DEBIAN.md") {
    Remove-Item "GUIDE_DEPLOIEMENT_DEBIAN.md" -Force
    Write-Host "  Supprime: GUIDE_DEPLOIEMENT_DEBIAN.md (doublon)" -ForegroundColor Yellow
    $filesRemoved++
}

# Supprimer LISEZMOI_DEPLOIEMENT.md (info incluse dans GUIDE_RAPIDE)
if (Test-Path "LISEZMOI_DEPLOIEMENT.md") {
    Remove-Item "LISEZMOI_DEPLOIEMENT.md" -Force
    Write-Host "  Supprime: LISEZMOI_DEPLOIEMENT.md (info dans GUIDE_RAPIDE)" -ForegroundColor Yellow
    $filesRemoved++
}

# Supprimer AUTHENTICATION_GUIDE.md si vide ou redondant
if (Test-Path "AUTHENTICATION_GUIDE.md") {
    Remove-Item "AUTHENTICATION_GUIDE.md" -Force
    Write-Host "  Supprime: AUTHENTICATION_GUIDE.md (info dans README)" -ForegroundColor Yellow
    $filesRemoved++
}

# Supprimer REFERENCE_RAPIDE.md si redondant avec QUICKSTART
if (Test-Path "REFERENCE_RAPIDE.md") {
    Remove-Item "REFERENCE_RAPIDE.md" -Force
    Write-Host "  Supprime: REFERENCE_RAPIDE.md (doublon de QUICKSTART)" -ForegroundColor Yellow
    $filesRemoved++
}

# 5. Supprimer les fichiers OderController mal nommes (typo)
Write-Host "Suppression des fichiers avec typos..." -ForegroundColor Cyan
$typoFiles = @(
    "services/payementorders/src/main/java/com/expertise/ebudget/payementorders/controller/OderController.java",
    "services/payementorders/src/main/java/com/expertise/ebudget/payementorders/service/PaymentOderService.java"
)

foreach ($file in $typoFiles) {
    if (Test-Path $file) {
        Remove-Item $file -Force
        Write-Host "  Supprime: $file (typo - utiliser OrderController)" -ForegroundColor Yellow
        $filesRemoved++
    }
}

# 6. Supprimer les fichiers ReactiveRolesConverter et SupportingDocumentController marques pour suppression
Write-Host "Suppression des fichiers obsoletes..." -ForegroundColor Cyan
$obsoleteFiles = @(
    "services/gateway/src/main/java/com/expertise/ebudget/gateway/security/ReactiveRolesConverter.java",
    "services/payementorders/src/main/java/com/expertise/ebudget/payementorders/controller/SupportingDocumentController.java",
    "services/payementorders/src/main/java/com/expertise/ebudget/payementorders/entity/supportingDocument/SupportingDocumentRequest.java",
    "services/budget/src/main/java/com/expertise/ebudget/budget/entity/center/CenterRequest.java"
)

foreach ($file in $obsoleteFiles) {
    if (Test-Path $file) {
        Remove-Item $file -Force
        Write-Host "  Supprime: $file (obsolete)" -ForegroundColor Yellow
        $filesRemoved++
    }
}

# 7. Supprimer le fichier paymentOrders-service.yml mal nomme
Write-Host "Suppression des fichiers de config dupliques..." -ForegroundColor Cyan
if (Test-Path "services/config-server/src/main/resources/settings/paymentOrders-service.yml") {
    Remove-Item "services/config-server/src/main/resources/settings/paymentOrders-service.yml" -Force
    Write-Host "  Supprime: paymentOrders-service.yml (utiliser paymentorders-service.yml)" -ForegroundColor Yellow
    $filesRemoved++
}

# 8. Supprimer les fichiers .idea non necessaires
Write-Host "Nettoyage des fichiers IDE..." -ForegroundColor Cyan
if (Test-Path ".idea/modules.xml") {
    Remove-Item ".idea/modules.xml" -Force
    Write-Host "  Supprime: .idea/modules.xml" -ForegroundColor Yellow
    $filesRemoved++
}

Write-Host "==========================================" -ForegroundColor Green
Write-Host "Nettoyage termine!" -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Green
Write-Host ""
Write-Host "Fichiers/dossiers supprimes: $filesRemoved" -ForegroundColor Yellow
Write-Host ""
Write-Host "Fichiers conserves:" -ForegroundColor Cyan
Write-Host "  - create-package.ps1 (creation de package)" -ForegroundColor White
Write-Host "  - clean-project.ps1/sh (nettoyage)" -ForegroundColor White
Write-Host "  - deploy-debian.sh (deploiement)" -ForegroundColor White
Write-Host "  - fix-flyway.sh (correction Flyway)" -ForegroundColor White
Write-Host "  - backup-database.sh (sauvegarde)" -ForegroundColor White
Write-Host "  - restore-database.sh (restauration)" -ForegroundColor White
Write-Host "  - install-docker-debian.sh (installation Docker)" -ForegroundColor White
Write-Host "  - README.md (documentation principale)" -ForegroundColor White
Write-Host "  - DEPLOYMENT_GUIDE_DEBIAN.md (guide deploiement)" -ForegroundColor White
Write-Host "  - GUIDE_RAPIDE_DEPLOIEMENT.md (guide rapide)" -ForegroundColor White
Write-Host "  - QUICKSTART.md (demarrage rapide)" -ForegroundColor White
Write-Host "  - ARCHITECTURE.md (architecture)" -ForegroundColor White
Write-Host "  - CHANGELOG.md (historique versions)" -ForegroundColor White
Write-Host "  - CHECKLIST_DEPLOIEMENT.md (checklist)" -ForegroundColor White
