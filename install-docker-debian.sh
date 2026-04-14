#!/bin/bash

###############################################################################
# Script d'installation de Docker et Docker Compose sur Debian
###############################################################################

set -e

GREEN='\033[0;32m'
RED='\033[0;31m'
BLUE='\033[0;34m'
NC='\033[0m'

log() {
    echo -e "${GREEN}[$(date +'%Y-%m-%d %H:%M:%S')]${NC} $1"
}

error() {
    echo -e "${RED}[ERROR]${NC} $1"
    exit 1
}

info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

# Vérifier les privilèges root
if [ "$EUID" -ne 0 ]; then
    error "Ce script doit être exécuté en tant que root (utilisez sudo)"
fi

log "=========================================="
log "Installation de Docker sur Debian"
log "=========================================="

# Mise à jour du système
log "Mise à jour du système..."
apt-get update
apt-get upgrade -y

# Installation des prérequis
log "Installation des prérequis..."
apt-get install -y \
    apt-transport-https \
    ca-certificates \
    curl \
    gnupg \
    lsb-release \
    software-properties-common

# Ajout de la clé GPG Docker
log "Ajout de la clé GPG Docker..."
mkdir -p /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/debian/gpg | gpg --dearmor -o /etc/apt/keyrings/docker.gpg

# Ajout du dépôt Docker
log "Ajout du dépôt Docker..."
echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/debian \
  $(lsb_release -cs) stable" | tee /etc/apt/sources.list.d/docker.list > /dev/null

# Installation de Docker
log "Installation de Docker..."
apt-get update
apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

# Démarrer Docker
log "Démarrage de Docker..."
systemctl start docker
systemctl enable docker

# Vérifier l'installation
log "Vérification de l'installation..."
docker --version
docker compose version

# Créer le groupe docker si nécessaire et ajouter l'utilisateur actuel
if [ -n "$SUDO_USER" ]; then
    log "Ajout de l'utilisateur $SUDO_USER au groupe docker..."
    usermod -aG docker "$SUDO_USER"
    info "Déconnectez-vous et reconnectez-vous pour que les changements prennent effet"
fi

# Test Docker
log "Test de Docker..."
docker run hello-world

log "=========================================="
log "✓ Docker installé avec succès!"
log "=========================================="
info "Versions installées:"
docker --version
docker compose version
