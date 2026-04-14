# Checklist de Déploiement eBudget sur Debian

Version rapide pour déploiement sur primora.hd.free.fr

## Phase 1: Préparation du Serveur (30 min)

### Connexion et Mise à Jour
- [ ] Connexion SSH au serveur: `ssh user@primora.hd.free.fr`
- [ ] Mise à jour système: `sudo apt update && sudo apt upgrade -y`
- [ ] Installation outils de base: `sudo apt install -y curl wget git nano vim htop net-tools ufw`

### Installation Docker
- [ ] Installation Docker:
  ```bash
  curl -fsSL https://get.docker.com -o get-docker.sh
  sudo sh get-docker.sh
  ```
- [ ] Installation Docker Compose:
  ```bash
  sudo curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
  sudo chmod +x /usr/local/bin/docker-compose
  ```
- [ ] Ajouter utilisateur au groupe docker: `sudo usermod -aG docker $USER`
- [ ] Vérification: `docker --version` et `docker-compose --version`

### Installation Nginx et Certbot
- [ ] Installation Nginx: `sudo apt install -y nginx`
- [ ] Installation Certbot: `sudo apt install -y certbot python3-certbot-nginx`
- [ ] Démarrage Nginx: `sudo systemctl start nginx && sudo systemctl enable nginx`

## Phase 2: Configuration Firewall (10 min)

- [ ] Autoriser SSH: `sudo ufw allow 22/tcp`
- [ ] Autoriser HTTP: `sudo ufw allow 80/tcp`
- [ ] Autoriser HTTPS: `sudo ufw allow 443/tcp`
- [ ] Activer UFW: `sudo ufw enable`
- [ ] Vérifier: `sudo ufw status verbose`

## Phase 3: Préparation des Répertoires (5 min)

- [ ] Créer structure:
  ```bash
  sudo mkdir -p /opt/ebudget/{backend,frontend,data/{postgres,redis,backups},logs,scripts}
  sudo chown -R $USER:$USER /opt/ebudget
  ```

## Phase 4: Transfert du Projet (20 min)

### Backend
- [ ] Sur Windows: Compresser le backend
  ```powershell
  cd "C:\Users\henan\Desktop\Gestion Budgetaire\backend\ebudget"
  tar -czf ebudget-backend.tar.gz .
  ```
- [ ] Transférer: `scp ebudget-backend.tar.gz user@primora.hd.free.fr:/opt/ebudget/`
- [ ] Sur serveur: Extraire
  ```bash
  cd /opt/ebudget
  tar -xzf ebudget-backend.tar.gz -C backend/
  rm ebudget-backend.tar.gz
  ```

### Frontend
- [ ] Sur Windows: Build Angular
  ```powershell
  cd frontend
  npm run build -- --configuration=production
  tar -czf angular-app.tar.gz dist/
  ```
- [ ] Transférer: `scp angular-app.tar.gz user@primora.hd.free.fr:/opt/ebudget/`
- [ ] Sur serveur: Extraire
  ```bash
  cd /opt/ebudget/frontend
  tar -xzf ../angular-app.tar.gz --strip-components=2
  rm ../angular-app.tar.gz
  sudo chown -R www-data:www-data /opt/ebudget/frontend
  ```

## Phase 5: Configuration Production (15 min)

### Générer les Secrets
- [ ] Générer JWT secret: `openssl rand -base64 64`
- [ ] Générer PostgreSQL password: `openssl rand -base64 32`
- [ ] Générer Redis password: `openssl rand -base64 32`
- [ ] Noter ces valeurs dans un endroit sûr!

### Créer .env.production
- [ ] Créer fichier: `nano /opt/ebudget/backend/.env.production`
- [ ] Copier le template du guide et remplir avec vos secrets
- [ ] Variables importantes à configurer:
  - `POSTGRES_USER=ebudget_prod`
  - `POSTGRES_PASSWORD=<votre_mot_de_passe>`
  - `REDIS_PASSWORD=<votre_mot_de_passe>`
  - `JWT_SECRET=<secret_généré>`
  - `CORS_ALLOWED_ORIGINS=https://primora.hd.free.fr,http://primora.hd.free.fr`
- [ ] Sécuriser: `chmod 600 /opt/ebudget/backend/.env.production`

### Vérifier docker-compose.prod.yml
- [ ] Fichier existe: `ls -la /opt/ebudget/backend/docker-compose.prod.yml`
- [ ] Copier depuis le guide si nécessaire

## Phase 6: Configuration Nginx (15 min)

### Configuration HTTP (temporaire)
- [ ] Créer config: `sudo nano /etc/nginx/sites-available/ebudget`
- [ ] Copier la configuration du guide (section HTTP d'abord)
- [ ] Activer: `sudo ln -s /etc/nginx/sites-available/ebudget /etc/nginx/sites-enabled/`
- [ ] Désactiver default: `sudo rm /etc/nginx/sites-enabled/default`
- [ ] Tester: `sudo nginx -t`
- [ ] Recharger: `sudo systemctl reload nginx`
- [ ] Vérifier: `curl -I http://primora.hd.free.fr`

## Phase 7: Déploiement Backend (30 min)

### Build et Démarrage
- [ ] Aller dans le répertoire: `cd /opt/ebudget/backend`
- [ ] Charger variables: `export $(cat .env.production | xargs)`
- [ ] Build images (peut prendre 10-15 min):
  ```bash
  docker-compose -f docker-compose.prod.yml build --no-cache
  ```
- [ ] Démarrer services:
  ```bash
  docker-compose -f docker-compose.prod.yml up -d
  ```
- [ ] Attendre 2-3 minutes pour le démarrage

### Vérification
- [ ] Voir les conteneurs: `docker ps`
- [ ] Tous les services doivent être "Up"
- [ ] Vérifier les logs: `docker-compose -f docker-compose.prod.yml logs`
- [ ] Tester Gateway: `curl http://localhost:8222/actuator/health`
- [ ] Devrait retourner: `{"status":"UP"}`

### Vérification Base de Données
- [ ] Connexion: `docker exec -it ms_postgres psql -U ebudget_prod`
- [ ] Lister DB: `\l`
- [ ] Devrait voir: user_db, center_db, budget_db, paymentorders_db
- [ ] Quitter: `\q`

## Phase 8: Configuration SSL (20 min)

### Option A: Let's Encrypt (recommandé)
- [ ] Arrêter Nginx: `sudo systemctl stop nginx`
- [ ] Obtenir certificat:
  ```bash
  sudo certbot certonly --standalone -d primora.hd.free.fr
  ```
- [ ] Si succès, passer à "Configuration HTTPS"
- [ ] Si échec, essayer Option B

### Option B: Certificat Auto-signé (si Let's Encrypt échoue)
- [ ] Créer certificat:
  ```bash
  sudo mkdir -p /etc/nginx/ssl
  sudo openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
    -keyout /etc/nginx/ssl/ebudget.key \
    -out /etc/nginx/ssl/ebudget.crt
  ```

### Configuration HTTPS
- [ ] Éditer Nginx: `sudo nano /etc/nginx/sites-available/ebudget`
- [ ] Remplacer par la configuration HTTPS du guide
- [ ] Ajuster le chemin des certificats selon Option A ou B
- [ ] Tester: `sudo nginx -t`
- [ ] Démarrer: `sudo systemctl start nginx`
- [ ] Vérifier: `curl -I https://primora.hd.free.fr`

## Phase 9: Tests de Fonctionnement (15 min)

### Tests Frontend
- [ ] Ouvrir navigateur: `https://primora.hd.free.fr`
- [ ] Page Angular doit se charger
- [ ] Vérifier console navigateur (F12) - pas d'erreurs CORS

### Tests API
- [ ] Test endpoint: `curl https://primora.hd.free.fr/api/v1/auth/login`
- [ ] Test santé:
  ```bash
  curl http://localhost:8222/actuator/health
  curl http://localhost:8761/actuator/health
  curl http://localhost:8040/actuator/health
  curl http://localhost:8050/actuator/health
  curl http://localhost:8060/actuator/health
  curl http://localhost:8070/actuator/health
  ```
- [ ] Tous doivent retourner `{"status":"UP"}`

### Tests Eureka
- [ ] Créer tunnel SSH depuis votre PC:
  ```bash
  ssh -L 8761:localhost:8761 user@primora.hd.free.fr
  ```
- [ ] Ouvrir navigateur: `http://localhost:8761`
- [ ] Vérifier que tous les services sont enregistrés

## Phase 10: Sécurisation (20 min)

### Fail2Ban
- [ ] Installer: `sudo apt install -y fail2ban`
- [ ] Configurer: `sudo cp /etc/fail2ban/jail.conf /etc/fail2ban/jail.local`
- [ ] Activer SSH protection dans jail.local
- [ ] Démarrer: `sudo systemctl enable fail2ban && sudo systemctl start fail2ban`
- [ ] Vérifier: `sudo fail2ban-client status`

### Scripts de Maintenance
- [ ] Copier scripts:
  ```bash
  cp /opt/ebudget/backend/scripts/*.sh /opt/ebudget/scripts/
  chmod +x /opt/ebudget/scripts/*.sh
  ```

### Backup Automatique
- [ ] Créer script backup: Utiliser le script du guide
- [ ] Rendre exécutable: `chmod +x /opt/ebudget/scripts/backup-postgres.sh`
- [ ] Sécuriser: `chmod 700 /opt/ebudget/scripts/backup-postgres.sh`
- [ ] Configurer cron:
  ```bash
  crontab -e
  # Ajouter: 0 2 * * * /opt/ebudget/scripts/backup-postgres.sh
  ```

### Rotation des Logs
- [ ] Créer config: `sudo nano /etc/logrotate.d/ebudget`
- [ ] Copier la configuration du guide
- [ ] Tester: `sudo logrotate -d /etc/logrotate.d/ebudget`

## Phase 11: Monitoring (10 min)

### Health Check
- [ ] Installer script: Les scripts sont déjà copiés
- [ ] Tester: `/opt/ebudget/scripts/health-check.sh`
- [ ] Doit montrer "All systems operational"

### Monitoring Continu
- [ ] Configurer cron pour monitoring:
  ```bash
  crontab -e
  # Ajouter: */5 * * * * /opt/ebudget/scripts/monitor.sh
  ```

## Phase 12: Tests Finaux (15 min)

### Checklist Fonctionnelle
- [ ] Frontend accessible via HTTPS
- [ ] Pas d'erreurs dans la console navigateur
- [ ] API répond correctement
- [ ] Authentification fonctionne (test depuis l'app)
- [ ] Tous les services Docker sont "Up"
- [ ] Eureka montre tous les services
- [ ] Backup automatique configuré
- [ ] Certificat SSL valide (ou warning pour auto-signé)

### Performance
- [ ] Temps de chargement < 3s
- [ ] API répond en < 1s
- [ ] Pas d'erreurs dans les logs

### Sécurité
- [ ] Firewall actif: `sudo ufw status`
- [ ] Fail2Ban actif: `sudo fail2ban-client status`
- [ ] Ports internes non accessibles depuis l'extérieur
- [ ] Fichier .env.production sécurisé (permissions 600)

## Post-Déploiement

### Documentation
- [ ] Noter tous les mots de passe dans un gestionnaire sécurisé
- [ ] Noter l'emplacement des backups
- [ ] Noter les commandes importantes
- [ ] Sauvegarder la configuration Nginx

### Maintenance
- [ ] Programmer les mises à jour hebdomadaires
- [ ] Vérifier les backups quotidiens
- [ ] Surveiller l'espace disque
- [ ] Surveiller les logs d'erreur

### Tests de Production
- [ ] Créer un utilisateur test
- [ ] Créer un budget test
- [ ] Tester toutes les fonctionnalités principales
- [ ] Vérifier les exports/imports
- [ ] Tester la restauration d'un backup

## Temps Total Estimé

- **Préparation serveur**: 1h
- **Configuration**: 45 min
- **Déploiement**: 1h
- **Sécurisation**: 30 min
- **Tests**: 30 min
- **Total**: ~3h30 - 4h

## Commandes d'Urgence

### Si tout plante
```bash
# Arrêter tout
cd /opt/ebudget/backend
docker-compose -f docker-compose.prod.yml down

# Vérifier l'espace disque
df -h

# Nettoyer Docker si nécessaire
docker system prune -a

# Redémarrer
docker-compose -f docker-compose.prod.yml up -d
```

### Si un service ne démarre pas
```bash
# Voir les logs
docker logs <nom-service>

# Redémarrer le service
docker restart <nom-service>

# Rebuild si nécessaire
docker-compose -f docker-compose.prod.yml build --no-cache <nom-service>
docker-compose -f docker-compose.prod.yml up -d <nom-service>
```

### Si 502 Bad Gateway
```bash
# Vérifier Gateway
docker logs gateway-service

# Redémarrer Gateway
docker restart gateway-service

# Vérifier Nginx
sudo nginx -t
sudo systemctl reload nginx
```

## Contacts et Ressources

### Documentation
- Guide complet: `GUIDE_DEPLOIEMENT_DEBIAN.md`
- Référence rapide: `REFERENCE_RAPIDE.md`
- Architecture: `ARCHITECTURE.md`

### Logs à Vérifier
- Nginx: `/var/log/nginx/ebudget-*.log`
- Docker: `docker-compose logs`
- Système: `sudo journalctl -xe`

### Scripts Utilitaires
- Deploy: `/opt/ebudget/scripts/deploy.sh`
- Health Check: `/opt/ebudget/scripts/health-check.sh`
- Backup: `/opt/ebudget/scripts/backup-postgres.sh`

---

**Important**: Cochez chaque élément au fur et à mesure. Ne passez pas à la phase suivante si la phase actuelle n'est pas complète!

**Bon déploiement! 🚀**
