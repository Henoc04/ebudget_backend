#!/bin/bash

###############################################################################
# Script de backup de la base de données eBudget
###############################################################################

set -e

GREEN='\033[0;32m'
RED='\033[0;31m'
NC='\033[0m'

BACKUP_DIR="/opt/ebudget-backups"
RETENTION_DAYS=${BACKUP_RETENTION_DAYS:-30}
TIMESTAMP=$(date +%Y%m%d_%H%M%S)

log() {
    echo -e "${GREEN}[$(date +'%Y-%m-%d %H:%M:%S')]${NC} $1"
}

error() {
    echo -e "${RED}[ERROR]${NC} $1"
    exit 1
}

# Créer le répertoire de backup
mkdir -p "$BACKUP_DIR"

# Vérifier que PostgreSQL est en cours d'exécution
if ! docker ps | grep -q ms_postgres; then
    error "Le conteneur PostgreSQL n'est pas en cours d'exécution"
fi

log "Démarrage du backup de la base de données..."

# Backup complet de toutes les bases
BACKUP_FILE="$BACKUP_DIR/ebudget_full_backup_$TIMESTAMP.sql"
docker exec ms_postgres pg_dumpall -U postgres > "$BACKUP_FILE"

if [ -f "$BACKUP_FILE" ]; then
    # Compresser le backup
    gzip "$BACKUP_FILE"
    BACKUP_FILE="$BACKUP_FILE.gz"

    SIZE=$(du -h "$BACKUP_FILE" | cut -f1)
    log "✓ Backup créé avec succès: $BACKUP_FILE ($SIZE)"

    # Nettoyer les anciens backups
    log "Nettoyage des backups de plus de $RETENTION_DAYS jours..."
    find "$BACKUP_DIR" -name "ebudget_*.sql.gz" -mtime +$RETENTION_DAYS -delete

    # Lister les backups disponibles
    log "Backups disponibles:"
    ls -lh "$BACKUP_DIR"/*.gz 2>/dev/null || log "Aucun backup trouvé"
else
    error "Échec de la création du backup"
fi

log "Backup terminé avec succès"
