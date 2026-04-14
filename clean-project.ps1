# Script PowerShell de nettoyage complet du projet eBudget

Write-Host "==========================================" -ForegroundColor Green
Write-Host "Nettoyage complet du projet eBudget" -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Green

# 1. Arreter tous les conteneurs Docker
Write-Host "Arret des conteneurs Docker..." -ForegroundColor Cyan
if (Test-Path "docker-compose.yml") {
    docker-compose down -v 2>$null
    Write-Host "Conteneurs Docker arretes" -ForegroundColor Green
}

# 2. Nettoyer Maven
Write-Host "Nettoyage des fichiers de build Maven..." -ForegroundColor Cyan
if (Test-Path "pom.xml") {
    if (Test-Path "mvnw.cmd") {
        .\mvnw.cmd clean 2>$null
    } else {
        mvn clean 2>$null
    }
}

# Nettoyer manuellement les repertoires target
Write-Host "Suppression des repertoires target..." -ForegroundColor Cyan
Get-ChildItem -Path . -Recurse -Directory -Filter "target" -ErrorAction SilentlyContinue | Remove-Item -Recurse -Force
Write-Host "Repertoires target/ supprimes" -ForegroundColor Green

# 3. Nettoyer les fichiers de log
Write-Host "Nettoyage des fichiers de log..." -ForegroundColor Cyan
Get-ChildItem -Path . -Recurse -Filter "*.log" -ErrorAction SilentlyContinue | Remove-Item -Force
Write-Host "Fichiers .log supprimes" -ForegroundColor Green

# 4. Nettoyer les fichiers temporaires
Write-Host "Nettoyage des fichiers temporaires..." -ForegroundColor Cyan
Get-ChildItem -Path . -Recurse -Include "*.tmp","*.swp","*~",".DS_Store" -ErrorAction SilentlyContinue | Remove-Item -Force
Write-Host "Fichiers temporaires supprimes" -ForegroundColor Green

# 5. Nettoyer les fichiers de classe Java
Write-Host "Nettoyage des fichiers .class..." -ForegroundColor Cyan
Get-ChildItem -Path . -Recurse -Filter "*.class" -ErrorAction SilentlyContinue | Remove-Item -Force
Write-Host "Fichiers .class supprimes" -ForegroundColor Green

# 6. Nettoyer les repertoires de build
Write-Host "Nettoyage des repertoires de build..." -ForegroundColor Cyan
Get-ChildItem -Path . -Recurse -Directory -Include "build","out","bin" -ErrorAction SilentlyContinue | Remove-Item -Recurse -Force
Write-Host "Repertoires de build supprimes" -ForegroundColor Green

# 7. Nettoyer les node_modules
Write-Host "Nettoyage des node_modules..." -ForegroundColor Cyan
Get-ChildItem -Path . -Recurse -Directory -Filter "node_modules" -ErrorAction SilentlyContinue | Remove-Item -Recurse -Force
Write-Host "Repertoires node_modules supprimes" -ForegroundColor Green

# 8. Nettoyer les images Docker inutilisees
Write-Host "Nettoyage des images Docker..." -ForegroundColor Cyan
docker image prune -f 2>$null
Write-Host "Images Docker nettoyees" -ForegroundColor Green

# 9. Nettoyer les volumes Docker orphelins
Write-Host "Nettoyage des volumes Docker..." -ForegroundColor Cyan
docker volume prune -f 2>$null
Write-Host "Volumes Docker nettoyes" -ForegroundColor Green

# 10. Nettoyer les reseaux Docker
Write-Host "Nettoyage des reseaux Docker..." -ForegroundColor Cyan
docker network prune -f 2>$null
Write-Host "Reseaux Docker nettoyes" -ForegroundColor Green

# 11. Nettoyer les packages de deploiement
Write-Host "Nettoyage des packages de deploiement..." -ForegroundColor Cyan
Get-ChildItem -Path . -Filter "ebudget-deploy-*.zip" -ErrorAction SilentlyContinue | Remove-Item -Force
Get-ChildItem -Path . -Filter "ebudget-deploy-*.tar.gz" -ErrorAction SilentlyContinue | Remove-Item -Force
Write-Host "Packages de deploiement supprimes" -ForegroundColor Green

Write-Host "==========================================" -ForegroundColor Green
Write-Host "Nettoyage termine avec succes!" -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Green

Write-Host ""
Write-Host "Espace disque disponible:" -ForegroundColor Yellow
Get-PSDrive C | Select-Object Used,Free

Write-Host ""
Write-Host "Le projet est maintenant propre et pret pour un nouveau build!" -ForegroundColor Cyan
Write-Host "Pour reconstruire: .\mvnw.cmd clean package -DskipTests" -ForegroundColor White
