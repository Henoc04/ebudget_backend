#!/bin/bash
###############################################################################
# eBudget - Reset Flyway (schema consolide V1)
# Usage : sudo bash fix-flyway.sh
# Supprime toutes les tables et historique Flyway puis redemarre les services.
# ATTENTION : efface toutes les donnees applicatives !
###############################################################################
set -e
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'
log()     { echo -e "${GREEN}[$(date +%T)]${NC} $1"; }
warning() { echo -e "${YELLOW}[AVERT]${NC} $1"; }
error()   { echo -e "${RED}[ERREUR]${NC} $1"; exit 1; }

COMPOSE_FILE="${COMPOSE_FILE:-docker-compose.prod.yml}"
docker ps | grep -q ms_postgres || error "PostgreSQL (ms_postgres) non demarré."

log "=========================================="
log "  Reset Flyway - schema consolide V1"
log "=========================================="
warning "Suppression de TOUTES les tables : budget / center / payment / users_db"
read -r -p "Continuer ? (tapez OUI) : " confirm
[ "$confirm" = "OUI" ] || { echo "Annule."; exit 0; }

log "Arret des services applicatifs..."
docker compose -f "$COMPOSE_FILE" stop \
    budget-service center-service user-service paymentorders-service gateway-service 2>/dev/null || true

reset_db() {
    local db=$1
    log "Reset DB : $db"
    docker exec ms_postgres psql -U postgres -d "$db" -c "
        DO \$body\$
        DECLARE r RECORD;
        BEGIN
            SET session_replication_role = replica;
            FOR r IN (SELECT tablename FROM pg_tables
                      WHERE schemaname = 'public'
                        AND tablename <> 'flyway_schema_history') LOOP
                EXECUTE 'DROP TABLE IF EXISTS ' || quote_ident(r.tablename) || ' CASCADE';
            END LOOP;
            DROP TABLE IF EXISTS flyway_schema_history;
            SET session_replication_role = DEFAULT;
        END\$body\$;
    " && log "  OK $db" || warning "  $db : echec (peut-etre vide)"
}

reset_db budget
reset_db center
reset_db payment
reset_db users_db

log "Redemarrage des services..."
docker compose -f "$COMPOSE_FILE" up -d user-service center-service budget-service paymentorders-service
sleep 20
docker compose -f "$COMPOSE_FILE" up -d gateway-service

log "=========================================="
log "  Reset termine. V1 en cours d'application."
log "  Logs : docker compose -f $COMPOSE_FILE logs -f"
log "=========================================="
