#!/bin/bash

###############################################################################
# eBudget - Script de déploiement pour serveur Debian
# Version: 2.0.0
###############################################################################

set -e

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# Répertoire où est extrait le package : /opt/ebudget/backend/
DEPLOY_DIR="/opt/ebudget/backend"
FRONTEND_DIR="/opt/ebudget/frontend"
BACKUP_DIR="/opt/ebudget-backups"
LOG_FILE="/var/log/ebudget-deploy.log"
COMPOSE_FILE="docker-compose.prod.yml"

###############################################################################
# Helpers
###############################################################################

log()     { echo -e "${GREEN}[$(date +'%Y-%m-%d %H:%M:%S')]${NC} $1" | tee -a "$LOG_FILE"; }
error()   { echo -e "${RED}[ERREUR]${NC} $1" | tee -a "$LOG_FILE"; exit 1; }
warning() { echo -e "${YELLOW}[AVERTISSEMENT]${NC} $1" | tee -a "$LOG_FILE"; }
info()    { echo -e "${BLUE}[INFO]${NC} $1" | tee -a "$LOG_FILE"; }

dc() { docker compose -f "$COMPOSE_FILE" "$@"; }

check_root() {
    [ "$EUID" -eq 0 ] || error "Ce script doit être exécuté en tant que root (sudo)"
}

check_dependencies() {
    log "Vérification des dépendances..."
    for dep in docker git; do
        command -v "$dep" &>/dev/null || error "$dep n'est pas installé."
    done
    docker compose version &>/dev/null || error "Docker Compose plugin manquant."
    log "✓ Dépendances OK"
}

check_structure() {
    log "Vérification de la structure du package..."
    [ -f "$DEPLOY_DIR/$COMPOSE_FILE" ]  || error "Fichier $COMPOSE_FILE introuvable dans $DEPLOY_DIR"
    [ -d "$FRONTEND_DIR" ]              || error "Dossier frontend introuvable dans $FRONTEND_DIR"
    [ -f "$DEPLOY_DIR/.env" ]           || error "Fichier .env introuvable dans $DEPLOY_DIR — copiez .env.production vers .env et remplissez-le."
    log "✓ Structure OK"
}

check_env_file() {
    log "Vérification du fichier .env..."
    for var in POSTGRES_PASSWORD JWT_SECRET REDIS_PASSWORD API_URL CORS_ALLOWED_ORIGINS; do
        grep -q "^${var}=" "$DEPLOY_DIR/.env" || error "Variable $var manquante dans .env"
        val=$(grep "^${var}=" "$DEPLOY_DIR/.env" | cut -d= -f2-)
        [ -z "$val" ] && error "Variable $var est vide dans .env"
    done
    log "✓ Fichier .env valide"
}

create_directories() {
    mkdir -p "$DEPLOY_DIR" "$FRONTEND_DIR" "$BACKUP_DIR" "$(dirname "$LOG_FILE")"
    log "✓ Répertoires créés"
}

backup_database() {
    [ "$SKIP_BACKUP" = "true" ] && return
    log "Sauvegarde de la base de données..."
    local ts; ts=$(date +%Y%m%d_%H%M%S)
    local file="$BACKUP_DIR/ebudget_backup_$ts.sql"
    if docker ps --format '{{.Names}}' | grep -q ms_postgres; then
        docker exec ms_postgres pg_dumpall -U postgres > "$file" 2>/dev/null || true
        [ -f "$file" ] && log "✓ Backup : $file" || warning "Backup échoué (ignoré)"
    else
        warning "PostgreSQL non démarré, backup ignoré"
    fi
}

stop_services() {
    log "Arrêt des services..."
    cd "$DEPLOY_DIR"
    dc down 2>/dev/null || true
    log "✓ Services arrêtés"
}

build_services() {
    log "Construction des images Docker (peut prendre plusieurs minutes)..."
    cd "$DEPLOY_DIR"
    dc build --no-cache
    log "✓ Images construites"
}

start_services() {
    log "Démarrage des services (ordre respecté)..."
    cd "$DEPLOY_DIR"

    log "  → PostgreSQL + Redis"
    dc up -d postgres redis
    sleep 15

    log "  → Config Server"
    dc up -d config-server
    wait_healthy config-server 90

    log "  → Discovery Server"
    dc up -d discovery-server
    wait_healthy discovery-server 90

    log "  → User Service"
    dc up -d user-service
    wait_healthy user-service 90

    log "  → Center + Budget + PaymentOrders"
    dc up -d center-service
    dc up -d budget-service
    dc up -d paymentorders-service
    sleep 30

    log "  → Gateway"
    dc up -d gateway-service
    wait_healthy gateway-service 90

    log "  → Frontend"
    dc up -d frontend

    log "✓ Tous les services démarrés"
}

wait_healthy() {
    local service=$1
    local timeout=${2:-60}
    local elapsed=0
    info "  Attente que $service soit healthy..."
    while [ $elapsed -lt $timeout ]; do
        status=$(docker inspect --format='{{.State.Health.Status}}' "$service" 2>/dev/null || echo "none")
        [ "$status" = "healthy" ] && { log "  ✓ $service est healthy"; return; }
        sleep 5; elapsed=$((elapsed + 5))
    done
    warning "$service n'est pas healthy après ${timeout}s — continuons quand même"
}

check_services_health() {
    log "État final des services :"
    cd "$DEPLOY_DIR"
    dc ps
}

cleanup() {
    log "Nettoyage des images inutilisées..."
    docker image prune -f
}

show_info() {
    local ip; ip=$(hostname -I | awk '{print $1}')
    local frontend_port; frontend_port=$(grep "^FRONTEND_PORT=" "$DEPLOY_DIR/.env" | cut -d= -f2- || echo "80")
    log "================================================"
    log "  Déploiement eBudget terminé avec succès !"
    log "================================================"
    echo ""
    info "Accès aux services :"
    echo "  Frontend    → http://$ip:${frontend_port:-80}"
    echo "  API Gateway → http://$ip:8222"
    echo "  Eureka      → http://$ip:8761"
    echo ""
    info "Commandes utiles :"
    echo "  Logs :       cd $DEPLOY_DIR && docker compose -f $COMPOSE_FILE logs -f"
    echo "  Arrêt :      cd $DEPLOY_DIR && docker compose -f $COMPOSE_FILE down"
    echo "  Statut :     cd $DEPLOY_DIR && docker compose -f $COMPOSE_FILE ps"
    echo "  Backup DB :  $DEPLOY_DIR/../backup-database.sh"
    echo ""
    info "Log de déploiement : $LOG_FILE"
}

###############################################################################
# Main
###############################################################################

main() {
    log "================================================"
    log "  eBudget — Déploiement Debian"
    log "================================================"

    while [[ $# -gt 0 ]]; do
        case $1 in
            --skip-backup) SKIP_BACKUP=true ;;
            --fresh)
                log "Installation fraîche — suppression des données existantes..."
                cd "$DEPLOY_DIR" 2>/dev/null || true
                dc down -v 2>/dev/null || true
                ;;
            *) error "Option inconnue : $1" ;;
        esac
        shift
    done

    check_root
    check_dependencies
    create_directories
    check_structure
    check_env_file
    backup_database
    stop_services
    build_services
    start_services
    sleep 20
    check_services_health
    cleanup
    show_info
}

trap 'error "Déploiement échoué. Voir $LOG_FILE"' ERR
main "$@"