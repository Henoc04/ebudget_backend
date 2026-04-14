# 🚀 Guide Rapide de Déploiement eBudget

## 📦 Étape 1: Créer le Package

Sur **votre machine Windows**:

```powershell
# Ouvrir PowerShell dans le répertoire du projet
cd "C:\Users\henan\Desktop\Gestion Budgetaire\backend\ebudget"

# Créer le package de déploiement
.\create-deployment-package.ps1
```

Cela va créer un fichier `ebudget-deploy-YYYYMMDD_HHMMSS.zip`

## 🌐 Étape 2: Transférer sur le Serveur

```bash
# Remplacez USER et SERVER_IP par vos valeurs
scp ebudget-deploy-*.zip user@SERVER_IP:/tmp/
```

## 🖥️ Étape 3: Déployer sur Debian

Connectez-vous au serveur:

```bash
ssh user@SERVER_IP
sudo su -
```

### Installer Docker (si nécessaire)

```bash
cd /tmp
unzip ebudget-deploy-*.zip
cd ebudget-deploy-*
chmod +x *.sh
./install-docker-debian.sh
```

### Configurer

```bash
# Créer le répertoire de déploiement
mkdir -p /opt/ebudget
cp -r * /opt/ebudget/
cd /opt/ebudget

# Configurer l'environnement
cp .env.production .env

# IMPORTANT: Modifier ces valeurs
nano .env
```

**Valeurs à modifier obligatoirement dans `.env`:**

```bash
# Générer des mots de passe sécurisés
POSTGRES_PASSWORD=$(openssl rand -base64 32)
REDIS_PASSWORD=$(openssl rand -base64 32)
JWT_SECRET=$(openssl rand -base64 48)

# Configurer CORS
CORS_ALLOWED_ORIGINS=https://votre-domaine.com
```

### Déployer

```bash
cd /opt/ebudget

# Première installation
./deploy-debian.sh --fresh --fix-flyway
```

## ✅ Étape 4: Vérifier

```bash
# Voir l'état
docker-compose ps

# Tous les services doivent être "healthy"
# Vérifier les logs
docker-compose logs -f gateway-service

# Tester l'API
curl http://localhost:8222/actuator/health
```

## 🌍 Accès aux Services

- **API Gateway**: `http://SERVER_IP:8222`
- **Eureka Dashboard**: `http://SERVER_IP:8761`
- **Swagger Center**: `http://SERVER_IP:8050/swagger-ui.html`
- **Swagger Budget**: `http://SERVER_IP:8060/swagger-ui.html`
- **Swagger User**: `http://SERVER_IP:8040/swagger-ui.html`

## 🔧 Commandes Utiles

```bash
# Voir les logs
docker-compose logs -f

# Redémarrer un service
docker-compose restart center-service

# Faire un backup
./backup-database.sh

# Restaurer un backup
./restore-database.sh /opt/ebudget-backups/backup.sql.gz
```

## 🐛 Résolution de Problèmes

### Erreur Flyway Checksum

```bash
cd /opt/ebudget
./fix-flyway.sh
docker-compose restart center-service
```

### Service ne démarre pas

```bash
# Voir les logs détaillés
docker-compose logs center-service

# Redémarrer proprement
docker-compose down
docker-compose up -d
```

### Réinitialisation complète (⚠️ PERTE DE DONNÉES)

```bash
cd /opt/ebudget
docker-compose down -v
./deploy-debian.sh --fresh --fix-flyway
```

## 📚 Documentation Complète

Pour plus de détails, consultez:
- `DEPLOYMENT_GUIDE_DEBIAN.md` - Guide complet
- `README.md` - Documentation générale
- `CHECKLIST_DEPLOIEMENT.md` - Checklist détaillée

## 🆘 Support

En cas de problème:
1. Consultez les logs: `/var/log/ebudget-deploy.log`
2. Vérifiez Docker: `docker-compose ps`
3. Consultez la documentation complète
