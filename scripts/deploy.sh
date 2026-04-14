#!/bin/bash

################################################################################
# Script de déploiement eBudget
# Usage: ./deploy.sh [option]
# Options:
#   install    - Installation complète du système
#   update     - Mise à jour de l'application
#   restart    - Redémarrage des services
#   backup     - Backup manuel de la base de données
#   logs       - Afficher les logs en temps réel
#   status     - Vérifier le statut des services
################################################################################

set -e  # Arrêter le script en cas d'erreur

# Couleurs pour l'affichage
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Variables
APP_DIR="/opt/ebudget"
BACKEND_DIR="$APP_DIR/backend"
FRONTEND_DIR="$APP_DIR/frontend"
LOG_DIR="$APP_DIR/logs"
BACKUP_DIR="$APP_DIR/data/backups"

################################################################################
# Fonctions utilitaires
################################################################################

log_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

log_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

log_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

check_root() {
    if [ "$EUID" -eq 0 ]; then
        log_error "Ne pas exécuter ce script en tant que root"
        exit 1
    fi
}

check_docker() {
    if ! command -v docker &> /dev/null; then
        log_error "Docker n'est pas installé"
        exit 1
    fi

    if ! command -v docker-compose &> /dev/null; then
        log_error "Docker Compose n'est pas installé"
        exit 1
    fi
}

################################################################################
# Fonctions principales
################################################################################

install_system() {
    log_info "Installation du système eBudget..."

    # Créer les répertoires
    log_info "Création des répertoires..."
    mkdir -p "$APP_DIR"/{backend,frontend,data/{postgres,redis,backups},logs,scripts}

    # Vérifier les prérequis
    check_docker

    log_success "Structure de répertoires créée"

    # Instructions suivantes
    echo ""
    log_info "Prochaines étapes :"
    echo "1. Copier le code backend dans: $BACKEND_DIR"
    echo "2. Copier le frontend Angular buildé dans: $FRONTEND_DIR"
    echo "3. Créer le fichier .env.production dans: $BACKEND_DIR"
    echo "4. Exécuter: ./deploy.sh update"
}

update_application() {
    log_info "Mise à jour de l'application eBudget..."

    cd "$BACKEND_DIR"

    # Vérifier que .env.production existe
    if [ ! -f ".env.production" ]; then
        log_error "Fichier .env.production non trouvé dans $BACKEND_DIR"
        exit 1
    fi

    # Charger les variables d'environnement
    log_info "Chargement des variables d'environnement..."
    export $(cat .env.production | xargs)

    # Backup avant mise à jour
    log_info "Backup de la base de données avant mise à jour..."
    backup_database

    # Build des images
    log_info "Build des images Docker..."
    docker-compose -f docker-compose.prod.yml build --no-cache

    # Arrêter les services
    log_info "Arrêt des services..."
    docker-compose -f docker-compose.prod.yml down

    # Démarrer les services
    log_info "Démarrage des services..."
    docker-compose -f docker-compose.prod.yml up -d

    # Attendre que les services soient prêts
    log_info "Attente du démarrage des services (60s)..."
    sleep 60

    # Vérifier le statut
    check_status

    log_success "Mise à jour terminée avec succès"
}

restart_services() {
    log_info "Redémarrage des services eBudget..."

    cd "$BACKEND_DIR"

    # Redémarrer tous les services
    docker-compose -f docker-compose.prod.yml restart

    # Attendre
    log_info "Attente du redémarrage (30s)..."
    sleep 30

    # Vérifier le statut
    check_status

    log_success "Services redémarrés"
}

backup_database() {
    log_info "Backup de la base de données..."

    # Créer le répertoire de backup
    mkdir -p "$BACKUP_DIR"

    # Variables
    DATE=$(date +%Y%m%d_%H%M%S)
    POSTGRES_USER="${POSTGRES_USER:-ebudget_prod}"

    # Backup
    log_info "Backup en cours..."
    docker exec ms_postgres pg_dumpall -U "$POSTGRES_USER" | gzip > "$BACKUP_DIR/all_databases_$DATE.sql.gz"

    if [ $? -eq 0 ]; then
        log_success "Backup créé: $BACKUP_DIR/all_databases_$DATE.sql.gz"
    else
        log_error "Erreur lors du backup"
        exit 1
    fi

    # Nettoyer les anciens backups (garder 7 jours)
    log_info "Nettoyage des anciens backups..."
    find "$BACKUP_DIR" -name "*.sql.gz" -type f -mtime +7 -delete

    log_success "Backup terminé"
}

view_logs() {
    log_info "Affichage des logs..."

    cd "$BACKEND_DIR"

    # Afficher les logs en temps réel
    docker-compose -f docker-compose.prod.yml logs -f --tail=100
}

check_status() {
    log_info "Vérification du statut des services..."

    cd "$BACKEND_DIR"

    echo ""
    echo "==================================="
    echo "    Statut des conteneurs Docker"
    echo "==================================="
    docker-compose -f docker-compose.prod.yml ps

    echo ""
    echo "==================================="
    echo "    Health Check API Gateway"
    echo "==================================="
    GATEWAY_HEALTH=$(curl -s http://localhost:8222/actuator/health)
    if [ $? -eq 0 ]; then
        echo "$GATEWAY_HEALTH" | jq '.' 2>/dev/null || echo "$GATEWAY_HEALTH"
        log_success "API Gateway est accessible"
    else
        log_error "API Gateway n'est pas accessible"
    fi

    echo ""
    echo "==================================="
    echo "    Eureka Dashboard"
    echo "==================================="
    EUREKA_HEALTH=$(curl -s http://localhost:8761/actuator/health)
    if [ $? -eq 0 ]; then
        log_success "Eureka est accessible"
    else
        log_error "Eureka n'est pas accessible"
    fi

    echo ""
    echo "==================================="
    echo "    Utilisation des ressources"
    echo "==================================="
    docker stats --no-stream --format "table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}"

    echo ""
}

show_menu() {
    echo ""
    echo "============================================"
    echo "    Script de Déploiement eBudget"
    echo "============================================"
    echo ""
    echo "Usage: $0 [option]"
    echo ""
    echo "Options disponibles:"
    echo "  install    - Installation complète du système"
    echo "  update     - Mise à jour de l'application"
    echo "  restart    - Redémarrage des services"
    echo "  backup     - Backup manuel de la base de données"
    echo "  logs       - Afficher les logs en temps réel"
    echo "  status     - Vérifier le statut des services"
    echo ""
    echo "Exemples:"
    echo "  $0 install"
    echo "  $0 update"
    echo "  $0 status"
    echo ""
}

################################################################################
# Programme principal
################################################################################

# Vérifier les arguments
if [ $# -eq 0 ]; then
    show_menu
    exit 0
fi

# Exécuter la commande
case "$1" in
    install)
        check_root
        install_system
        ;;
    update)
        check_root
        check_docker
        update_application
        ;;
    restart)
        check_root
        check_docker
        restart_services
        ;;
    backup)
        check_root
        check_docker
        backup_database
        ;;
    logs)
        check_docker
        view_logs
        ;;
    status)
        check_docker
        check_status
        ;;
    *)
        log_error "Option invalide: $1"
        show_menu
        exit 1
        ;;
esac

exit 0
