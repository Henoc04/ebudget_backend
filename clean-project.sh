#!/bin/bash

###############################################################################
# Script de nettoyage complet du projet eBudget
###############################################################################

set -e

GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

log() {
    echo -e "${GREEN}[CLEAN]${NC} $1"
}

warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

log "=========================================="
log "Nettoyage complet du projet eBudget"
log "=========================================="

# 1. Arrêter tous les conteneurs Docker
log "Arrêt des conteneurs Docker..."
if [ -f "docker-compose.yml" ]; then
    docker-compose down -v 2>/dev/null || warning "Aucun conteneur à arrêter"
else
    warning "Fichier docker-compose.yml introuvable"
fi

# 2. Nettoyer Maven (target/, *.jar, *.war)
log "Nettoyage des fichiers de build Maven..."
if [ -f "pom.xml" ]; then
    ./mvnw clean 2>/dev/null || mvn clean 2>/dev/null || warning "Impossible d'exécuter Maven clean"
fi

# Nettoyer manuellement les répertoires target
find . -type d -name "target" -exec rm -rf {} + 2>/dev/null || true
log "✓ Répertoires target/ supprimés"

# 3. Nettoyer les fichiers de log
log "Nettoyage des fichiers de log..."
find . -type f -name "*.log" -delete 2>/dev/null || true
log "✓ Fichiers .log supprimés"

# 4. Nettoyer les fichiers temporaires
log "Nettoyage des fichiers temporaires..."
find . -type f -name "*.tmp" -delete 2>/dev/null || true
find . -type f -name "*.swp" -delete 2>/dev/null || true
find . -type f -name "*~" -delete 2>/dev/null || true
find . -type f -name ".DS_Store" -delete 2>/dev/null || true
log "✓ Fichiers temporaires supprimés"

# 5. Nettoyer les fichiers de classe Java
log "Nettoyage des fichiers .class..."
find . -type f -name "*.class" -delete 2>/dev/null || true
log "✓ Fichiers .class supprimés"

# 6. Nettoyer les répertoires de build
log "Nettoyage des répertoires de build..."
find . -type d -name "build" -exec rm -rf {} + 2>/dev/null || true
find . -type d -name "out" -exec rm -rf {} + 2>/dev/null || true
find . -type d -name "bin" -exec rm -rf {} + 2>/dev/null || true
log "✓ Répertoires de build supprimés"

# 7. Nettoyer les node_modules (si présents)
log "Nettoyage des node_modules..."
find . -type d -name "node_modules" -exec rm -rf {} + 2>/dev/null || true
log "✓ Répertoires node_modules supprimés"

# 8. Nettoyer les images Docker inutilisées
log "Nettoyage des images Docker..."
docker image prune -f 2>/dev/null || warning "Impossible de nettoyer les images Docker"
log "✓ Images Docker nettoyées"

# 9. Nettoyer les volumes Docker orphelins
log "Nettoyage des volumes Docker..."
docker volume prune -f 2>/dev/null || warning "Impossible de nettoyer les volumes Docker"
log "✓ Volumes Docker nettoyés"

# 10. Nettoyer les réseaux Docker
log "Nettoyage des réseaux Docker..."
docker network prune -f 2>/dev/null || warning "Impossible de nettoyer les réseaux Docker"
log "✓ Réseaux Docker nettoyés"

# 11. Nettoyer le cache Maven local (optionnel)
if [ "$CLEAN_MAVEN_CACHE" = "true" ]; then
    log "Nettoyage du cache Maven local..."
    rm -rf ~/.m2/repository/com/expertise/ebudget 2>/dev/null || true
    log "✓ Cache Maven nettoyé"
fi

# 12. Afficher l'espace disque libéré
log "=========================================="
log "Nettoyage terminé avec succès!"
log "=========================================="

info "Espace disque disponible:"
df -h . | tail -1

info "Utilisation Docker:"
docker system df 2>/dev/null || warning "Docker n'est pas disponible"

log ""
log "Le projet est maintenant propre et prêt pour un nouveau build!"
log "Pour reconstruire: ./mvnw clean package -DskipTests"
