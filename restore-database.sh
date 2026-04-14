#!/bin/bash

###############################################################################
# Script de restauration de la base de données eBudget
###############################################################################

set -e

GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m'

BACKUP_DIR="/opt/ebudget-backups"

log() {
    echo -e "${GREEN}[$(date +'%Y-%m-%d %H:%M:%S')]${NC} $1"
}

error() {
    echo -e "${RED}[ERROR]${NC} $1"
    exit 1
}

warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

# Vérifier que PostgreSQL est en cours d'exécution
if ! docker ps | grep -q ms_postgres; then
    error "Le conteneur PostgreSQL n'est pas en cours d'exécution"
fi

# Vérifier qu'un fichier de backup est fourni
if [ -z "$1" ]; then
    log "Backups disponibles dans $BACKUP_DIR:"
    ls -lh "$BACKUP_DIR"/*.sql.gz 2>/dev/null || log "Aucun backup trouvé"
    echo ""
    error "Usage: $0 <fichier_backup.sql.gz>"
fi

BACKUP_FILE="$1"

if [ ! -f "$BACKUP_FILE" ]; then
    error "Le fichier de backup '$BACKUP_FILE' n'existe pas"
fi

warning "ATTENTION: Cette opération va REMPLACER toutes les données actuelles!"
read -p "Êtes-vous sûr de vouloir continuer? (yes/no): " confirm

if [ "$confirm" != "yes" ]; then
    log "Restauration annulée"
    exit 0
fi

log "Démarrage de la restauration..."

# Arrêter les services applicatifs
log "Arrêt des services applicatifs..."
docker-compose stop gateway-service user-service center-service budget-service paymentorders-service

# Décompresser et restaurer
log "Restauration de la base de données..."
if [[ "$BACKUP_FILE" == *.gz ]]; then
    gunzip -c "$BACKUP_FILE" | docker exec -i ms_postgres psql -U postgres
else
    docker exec -i ms_postgres psql -U postgres < "$BACKUP_FILE"
fi

log "✓ Base de données restaurée avec succès"

# Redémarrer les services
log "Redémarrage des services..."
docker-compose up -d

log "Restauration terminée avec succès"
