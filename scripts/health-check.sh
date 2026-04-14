#!/bin/bash

################################################################################
# Script de vérification de santé eBudget
# Vérifie tous les composants du système
################################################################################

# Couleurs
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# Compteurs
TOTAL_CHECKS=0
PASSED_CHECKS=0
FAILED_CHECKS=0

################################################################################
# Fonctions
################################################################################

check_item() {
    local name="$1"
    local command="$2"

    TOTAL_CHECKS=$((TOTAL_CHECKS + 1))

    printf "%-50s" "Checking $name..."

    if eval "$command" &> /dev/null; then
        echo -e "${GREEN}[OK]${NC}"
        PASSED_CHECKS=$((PASSED_CHECKS + 1))
        return 0
    else
        echo -e "${RED}[FAILED]${NC}"
        FAILED_CHECKS=$((FAILED_CHECKS + 1))
        return 1
    fi
}

check_port() {
    local name="$1"
    local port="$2"

    TOTAL_CHECKS=$((TOTAL_CHECKS + 1))

    printf "%-50s" "Checking $name (port $port)..."

    if netstat -tuln | grep -q ":$port "; then
        echo -e "${GREEN}[OK]${NC}"
        PASSED_CHECKS=$((PASSED_CHECKS + 1))
        return 0
    else
        echo -e "${RED}[FAILED]${NC}"
        FAILED_CHECKS=$((FAILED_CHECKS + 1))
        return 1
    fi
}

check_url() {
    local name="$1"
    local url="$2"

    TOTAL_CHECKS=$((TOTAL_CHECKS + 1))

    printf "%-50s" "Checking $name..."

    local http_code=$(curl -s -o /dev/null -w "%{http_code}" "$url")

    if [ "$http_code" = "200" ] || [ "$http_code" = "302" ]; then
        echo -e "${GREEN}[OK] ($http_code)${NC}"
        PASSED_CHECKS=$((PASSED_CHECKS + 1))
        return 0
    else
        echo -e "${RED}[FAILED] ($http_code)${NC}"
        FAILED_CHECKS=$((FAILED_CHECKS + 1))
        return 1
    fi
}

################################################################################
# Vérifications
################################################################################

echo ""
echo "============================================"
echo "    eBudget Health Check"
echo "============================================"
echo ""

# 1. Vérifications système
echo "=== System Checks ==="
check_item "Docker daemon" "systemctl is-active docker"
check_item "Nginx service" "systemctl is-active nginx"
check_item "Disk space (> 10% free)" "[ $(df / | tail -1 | awk '{print $5}' | sed 's/%//') -lt 90 ]"
check_item "Memory available (> 500MB)" "[ $(free -m | awk 'NR==2{print $7}') -gt 500 ]"
echo ""

# 2. Vérifications Docker
echo "=== Docker Container Checks ==="
check_item "PostgreSQL container" "docker ps | grep -q ms_postgres"
check_item "Redis container" "docker ps | grep -q ms_redis"
check_item "Config Server container" "docker ps | grep -q config-server"
check_item "Discovery Server container" "docker ps | grep -q discovery-server"
check_item "Gateway Service container" "docker ps | grep -q gateway-service"
check_item "User Service container" "docker ps | grep -q user-service"
check_item "Center Service container" "docker ps | grep -q center-service"
check_item "Budget Service container" "docker ps | grep -q budget-service"
check_item "Payment Orders container" "docker ps | grep -q paymentorders-service"
echo ""

# 3. Vérifications des ports
echo "=== Port Checks ==="
check_port "HTTP (Nginx)" "80"
check_port "HTTPS (Nginx)" "443"
check_port "API Gateway" "8222"
echo ""

# 4. Vérifications des services
echo "=== Service Health Checks ==="
check_url "Config Server" "http://localhost:8888/actuator/health"
check_url "Discovery Server" "http://localhost:8761/actuator/health"
check_url "Gateway Service" "http://localhost:8222/actuator/health"
check_url "User Service" "http://localhost:8040/actuator/health"
check_url "Center Service" "http://localhost:8050/actuator/health"
check_url "Budget Service" "http://localhost:8060/actuator/health"
check_url "Payment Orders Service" "http://localhost:8070/actuator/health"
echo ""

# 5. Vérifications de la base de données
echo "=== Database Checks ==="
POSTGRES_USER="${POSTGRES_USER:-ebudget_prod}"
check_item "PostgreSQL connection" "docker exec ms_postgres pg_isready -U $POSTGRES_USER"
check_item "user_db database" "docker exec ms_postgres psql -U $POSTGRES_USER -lqt | cut -d \| -f 1 | grep -qw user_db"
check_item "center_db database" "docker exec ms_postgres psql -U $POSTGRES_USER -lqt | cut -d \| -f 1 | grep -qw center_db"
check_item "budget_db database" "docker exec ms_postgres psql -U $POSTGRES_USER -lqt | cut -d \| -f 1 | grep -qw budget_db"
check_item "paymentorders_db database" "docker exec ms_postgres psql -U $POSTGRES_USER -lqt | cut -d \| -f 1 | grep -qw paymentorders_db"
echo ""

# 6. Vérifications Redis
echo "=== Redis Checks ==="
REDIS_PASSWORD="${REDIS_PASSWORD:-redispassword}"
check_item "Redis connection" "docker exec ms_redis redis-cli -a $REDIS_PASSWORD ping | grep -q PONG"
echo ""

# 7. Vérifications Nginx
echo "=== Nginx Checks ==="
check_item "Nginx configuration" "nginx -t"
check_url "Frontend (HTTP)" "http://localhost"
if [ -f "/etc/letsencrypt/live/primora.hd.free.fr/fullchain.pem" ]; then
    check_url "Frontend (HTTPS)" "https://primora.hd.free.fr"
    check_item "SSL certificate valid" "[ $(openssl x509 -checkend 86400 -noout -in /etc/letsencrypt/live/primora.hd.free.fr/cert.pem 2>/dev/null; echo $?) -eq 0 ]"
fi
echo ""

# 8. Vérifications des logs
echo "=== Log Checks ==="
check_item "Nginx error log accessible" "test -r /var/log/nginx/ebudget-error.log"
check_item "Nginx access log accessible" "test -r /var/log/nginx/ebudget-access.log"
echo ""

# 9. Vérifications de sécurité
echo "=== Security Checks ==="
check_item "UFW firewall active" "ufw status | grep -q 'Status: active'"
check_item "Fail2Ban service" "systemctl is-active fail2ban"
check_item ".env.production permissions" "[ $(stat -c '%a' /opt/ebudget/backend/.env.production 2>/dev/null) = '600' ]"
echo ""

################################################################################
# Résumé
################################################################################

echo "============================================"
echo "    Health Check Summary"
echo "============================================"
echo ""
echo "Total checks:  $TOTAL_CHECKS"
echo -e "Passed:        ${GREEN}$PASSED_CHECKS${NC}"
echo -e "Failed:        ${RED}$FAILED_CHECKS${NC}"
echo ""

# Calculer le pourcentage
PERCENTAGE=$((PASSED_CHECKS * 100 / TOTAL_CHECKS))

if [ $FAILED_CHECKS -eq 0 ]; then
    echo -e "${GREEN}Status: All systems operational! (100%)${NC}"
    exit 0
elif [ $PERCENTAGE -ge 80 ]; then
    echo -e "${YELLOW}Status: Some issues detected ($PERCENTAGE%)${NC}"
    exit 1
else
    echo -e "${RED}Status: Critical issues detected! ($PERCENTAGE%)${NC}"
    exit 2
fi
