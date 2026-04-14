# Guide de Déploiement eBudget sur Debian

Ce guide vous accompagne pas à pas pour déployer eBudget sur un serveur Debian.

## 📋 Prérequis

- Serveur Debian 11 ou 12
- Accès root (ou sudo)
- Au moins 4 GB de RAM
- 20 GB d'espace disque disponible
- Connexion Internet

## 🚀 Installation Rapide

### Étape 1: Transférer les fichiers sur le serveur

```bash
# Sur votre machine locale, créer l'archive
cd "C:\Users\henan\Desktop\Gestion Budgetaire\backend\ebudget"
tar -czf ebudget-deploy.tar.gz \
    services/ \
    docker-compose.yml \
    docker-compose.prod.yml \
    init-databases.sql \
    .env.production \
    deploy-debian.sh \
    fix-flyway.sh \
    backup-database.sh \
    restore-database.sh \
    install-docker-debian.sh \
    pom.xml

# Transférer sur le serveur (remplacez USER et SERVER_IP)
scp ebudget-deploy.tar.gz user@SERVER_IP:/tmp/
```

### Étape 2: Se connecter au serveur

```bash
ssh user@SERVER_IP
sudo su -
```

### Étape 3: Installer Docker (si pas déjà installé)

```bash
cd /tmp
tar -xzf ebudget-deploy.tar.gz
chmod +x install-docker-debian.sh
./install-docker-debian.sh
```

### Étape 4: Préparer le déploiement

```bash
# Créer le répertoire de déploiement
mkdir -p /opt/ebudget
cd /opt/ebudget

# Extraire les fichiers
tar -xzf /tmp/ebudget-deploy.tar.gz -C /opt/ebudget

# Rendre les scripts exécutables
chmod +x *.sh

# Configurer l'environnement
cp .env.production .env
nano .env  # Modifiez les valeurs (voir section Configuration ci-dessous)
```

### Étape 5: Configuration du fichier .env

Éditez le fichier `/opt/ebudget/.env` et modifiez **OBLIGATOIREMENT** ces valeurs :

```bash
# CRITIQUE: Changez ces valeurs!
POSTGRES_PASSWORD=VotreMotDePasseSecurePostgres123!
REDIS_PASSWORD=VotreMotDePasseSecureRedis456!
JWT_SECRET=VotreCleSecreteJWTTresLongueAvecAuMoins32Caracteres!

# Pour la production, spécifiez vos domaines
CORS_ALLOWED_ORIGINS=https://votre-domaine.com,https://app.votre-domaine.com
```

**Générer des mots de passe sécurisés:**
```bash
# PostgreSQL password
openssl rand -base64 32

# Redis password
openssl rand -base64 32

# JWT Secret (minimum 32 caractères)
openssl rand -base64 48
```

### Étape 6: Déploiement

#### Option A: Première installation (recommandé)

```bash
cd /opt/ebudget
./deploy-debian.sh --fresh --fix-flyway
```

#### Option B: Mise à jour (conserve les données)

```bash
cd /opt/ebudget
./deploy-debian.sh --fix-flyway
```

Le script va automatiquement:
- ✅ Vérifier les dépendances
- ✅ Créer un backup de la base de données
- ✅ Corriger les problèmes Flyway
- ✅ Construire les images Docker
- ✅ Démarrer les services dans le bon ordre
- ✅ Vérifier l'état de santé des services

### Étape 7: Vérification

```bash
# Voir l'état des services
docker-compose ps

# Voir les logs
docker-compose logs -f

# Vérifier un service spécifique
docker-compose logs -f center-service

# Tester l'API
curl http://localhost:8222/actuator/health
```

## 🔧 Résolution du Problème Flyway

Si vous rencontrez l'erreur de checksum Flyway, utilisez le script dédié:

```bash
cd /opt/ebudget

# Arrêter les services
docker-compose stop

# Corriger Flyway
./fix-flyway.sh

# Redémarrer
docker-compose up -d
```

## 💾 Gestion des Sauvegardes

### Créer un backup manuel

```bash
cd /opt/ebudget
./backup-database.sh
```

Les backups sont stockés dans `/opt/ebudget-backups/`

### Restaurer un backup

```bash
cd /opt/ebudget
./restore-database.sh /opt/ebudget-backups/ebudget_full_backup_YYYYMMDD_HHMMSS.sql.gz
```

### Automatiser les backups (cron)

```bash
# Éditer le crontab
crontab -e

# Ajouter une sauvegarde quotidienne à 2h du matin
0 2 * * * /opt/ebudget/backup-database.sh >> /var/log/ebudget-backup.log 2>&1
```

## 🌐 Configuration du Pare-feu

```bash
# UFW (Uncomplicated Firewall)
apt-get install ufw

# Autoriser SSH
ufw allow 22/tcp

# Autoriser l'API Gateway
ufw allow 8222/tcp

# Optionnel: Eureka Dashboard (à sécuriser en production)
ufw allow 8761/tcp

# Activer le pare-feu
ufw enable

# Vérifier l'état
ufw status
```

## 🔐 Sécurisation

### 1. Utiliser HTTPS avec Nginx

```bash
# Installer Nginx
apt-get install nginx certbot python3-certbot-nginx

# Configuration Nginx pour l'API Gateway
cat > /etc/nginx/sites-available/ebudget <<EOF
server {
    listen 80;
    server_name votre-domaine.com;

    location / {
        proxy_pass http://localhost:8222;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
}
EOF

# Activer le site
ln -s /etc/nginx/sites-available/ebudget /etc/nginx/sites-enabled/
nginx -t
systemctl reload nginx

# Obtenir un certificat SSL
certbot --nginx -d votre-domaine.com
```

### 2. Limiter l'accès PostgreSQL

Modifiez `/opt/ebudget/docker-compose.yml`:

```yaml
postgres:
  # Supprimer l'exposition du port en production
  # ports:
  #   - "5432:5432"
```

### 3. Activer les logs d'audit

```bash
mkdir -p /var/log/ebudget
chown -R 1000:1000 /var/log/ebudget
```

## 📊 Surveillance

### Surveiller l'utilisation des ressources

```bash
# État global
docker stats

# Utilisation disque
df -h

# Logs système
journalctl -u docker -f
```

### Vérifier les services

```bash
# API Gateway
curl http://localhost:8222/actuator/health

# Eureka Dashboard
curl http://localhost:8761/

# Services individuels
docker-compose ps
```

## 🔄 Mise à Jour de l'Application

```bash
cd /opt/ebudget

# Récupérer les nouvelles modifications
git pull origin main

# OU transférer les nouveaux fichiers
scp -r services/ user@SERVER_IP:/opt/ebudget/

# Déployer la mise à jour
./deploy-debian.sh --fix-flyway
```

## 🛑 Arrêt et Redémarrage

```bash
cd /opt/ebudget

# Arrêter tous les services
docker-compose stop

# Démarrer tous les services
docker-compose start

# Redémarrer tous les services
docker-compose restart

# Arrêter et supprimer les conteneurs (garde les données)
docker-compose down

# Arrêter et SUPPRIMER LES DONNÉES
docker-compose down -v
```

## 📝 Commandes Utiles

```bash
# Voir les logs en temps réel
docker-compose logs -f

# Logs d'un service spécifique
docker-compose logs -f center-service

# Redémarrer un service spécifique
docker-compose restart center-service

# Reconstruire un service
docker-compose build --no-cache center-service
docker-compose up -d center-service

# Nettoyer les images inutilisées
docker system prune -a

# Voir l'utilisation de l'espace disque par Docker
docker system df
```

## 🐛 Dépannage

### Les services ne démarrent pas

```bash
# Vérifier les logs
docker-compose logs

# Vérifier l'espace disque
df -h

# Vérifier la mémoire
free -h

# Redémarrer Docker
systemctl restart docker
```

### Erreur de connexion à la base de données

```bash
# Vérifier que PostgreSQL est démarré
docker-compose ps postgres

# Voir les logs PostgreSQL
docker-compose logs postgres

# Se connecter à PostgreSQL
docker exec -it ms_postgres psql -U postgres
```

### Erreur Flyway persistante

```bash
# Option 1: Fix automatique
./fix-flyway.sh

# Option 2: Réinitialisation complète (PERTE DE DONNÉES)
docker-compose down -v
./deploy-debian.sh --fresh
```

### Port déjà utilisé

```bash
# Trouver quel processus utilise le port
lsof -i :8222

# Arrêter le processus
kill -9 PID
```

## 📞 Support

Pour plus d'informations, consultez:
- [README.md](README.md) - Documentation générale
- [ARCHITECTURE.md](ARCHITECTURE.md) - Architecture du système
- Logs: `/var/log/ebudget-deploy.log`

## ✅ Checklist Post-Déploiement

- [ ] Tous les services sont "healthy" dans `docker-compose ps`
- [ ] L'API Gateway répond sur le port 8222
- [ ] Les sauvegardes automatiques sont configurées
- [ ] Le pare-feu est activé et configuré
- [ ] HTTPS est configuré (production)
- [ ] Les mots de passe par défaut ont été changés
- [ ] Les logs sont surveillés
- [ ] La documentation de l'API est accessible
