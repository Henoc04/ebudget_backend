# eBudget - Deployment Guide

Complete guide for deploying eBudget microservices to production environments.

## Table of Contents

1. [Pre-Deployment Checklist](#pre-deployment-checklist)
2. [Docker Compose Production](#docker-compose-production)
3. [Kubernetes Deployment](#kubernetes-deployment)
4. [Cloud Provider Specific](#cloud-provider-specific)
5. [Database Setup](#database-setup)
6. [Security Hardening](#security-hardening)
7. [Monitoring Setup](#monitoring-setup)
8. [Backup & Recovery](#backup--recovery)
9. [Troubleshooting](#troubleshooting)

## Pre-Deployment Checklist

### Security

- [ ] Strong passwords for all services (PostgreSQL, Redis, PgAdmin)
- [ ] JWT secret generated with cryptographically secure method
- [ ] All secrets stored in secure secret management system
- [ ] HTTPS/TLS certificates obtained and configured
- [ ] CORS configured for production domains only
- [ ] Firewall rules configured
- [ ] Security groups/Network policies defined
- [ ] SSH keys configured for server access

### Environment

- [ ] `.env` file created with production values
- [ ] Database backups configured
- [ ] Monitoring and alerting set up
- [ ] Log aggregation configured
- [ ] DNS records configured
- [ ] Load balancer configured (if applicable)
- [ ] SSL/TLS termination configured

### Testing

- [ ] All tests passing
- [ ] Load testing completed
- [ ] Security scanning performed
- [ ] API documentation updated
- [ ] Health checks verified

### Infrastructure

- [ ] Sufficient resources allocated (CPU, RAM, Disk)
- [ ] High availability configured (if required)
- [ ] Disaster recovery plan documented
- [ ] Backup strategy implemented

## Docker Compose Production

### 1. Production Environment File

Create `.env.production`:

```env
# ===========================================
# PRODUCTION ENVIRONMENT
# ===========================================

# Spring Profile
SPRING_PROFILES_ACTIVE=prod

# PostgreSQL Configuration
POSTGRES_USER=ebudget_user
POSTGRES_PASSWORD=<STRONG_PASSWORD_HERE>
POSTGRES_PORT=5432

# Redis Configuration
REDIS_PASSWORD=<STRONG_REDIS_PASSWORD>
REDIS_PORT=6379

# JWT Configuration
# Generate with: openssl rand -base64 64
JWT_SECRET=<GENERATED_SECRET_64_CHARS>
JWT_ACCESS_EXPIRATION=900000      # 15 minutes
JWT_REFRESH_EXPIRATION=604800000  # 7 days

# Service Ports
CONFIG_SERVER_PORT=8888
DISCOVERY_SERVER_PORT=8761
GATEWAY_SERVICE_PORT=8222
USER_SERVICE_PORT=8040
CENTER_SERVICE_PORT=8050
BUDGET_SERVICE_PORT=8060
PAYMENTORDERS_SERVICE_PORT=8070

# CORS Configuration (Production domains)
CORS_ALLOWED_ORIGINS=https://app.ebudget.com,https://admin.ebudget.com

# Logging
LOG_LEVEL=WARN
SECURITY_LOG_LEVEL=ERROR
```

### 2. Deploy with Production Compose

```bash
# Pull latest images
docker-compose -f docker-compose.prod.yml pull

# Start services
docker-compose -f docker-compose.prod.yml up -d

# Check status
docker-compose -f docker-compose.prod.yml ps

# View logs
docker-compose -f docker-compose.prod.yml logs -f
```

### 3. Production Compose File

`docker-compose.prod.yml`:

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:17-alpine
    container_name: ms_postgres_prod
    restart: always
    environment:
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
    volumes:
      - postgres_prod_data:/var/lib/postgresql/data
      - ./init-databases.sql:/docker-entrypoint-initdb.d/init-databases.sql:ro
      - ./backups:/backups
    ports:
      - "127.0.0.1:${POSTGRES_PORT}:5432"  # Bind to localhost only
    networks:
      - ebudget-network
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${POSTGRES_USER}"]
      interval: 30s
      timeout: 10s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: ms_redis_prod
    restart: always
    command: redis-server --appendonly yes --requirepass ${REDIS_PASSWORD}
    volumes:
      - redis_prod_data:/data
    ports:
      - "127.0.0.1:${REDIS_PORT}:6379"  # Bind to localhost only
    networks:
      - ebudget-network
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "${REDIS_PASSWORD}", "ping"]
      interval: 30s
      timeout: 10s
      retries: 5

  # Services configuration...
  # (Copy from main docker-compose.yml with prod-specific settings)

volumes:
  postgres_prod_data:
    driver: local
  redis_prod_data:
    driver: local

networks:
  ebudget-network:
    driver: bridge
```

### 4. HTTPS Configuration

#### Using Nginx Reverse Proxy

`nginx.conf`:

```nginx
upstream ebudget_gateway {
    server localhost:8222;
}

server {
    listen 80;
    server_name app.ebudget.com;
    return 301 https://$server_name$request_uri;
}

server {
    listen 443 ssl http2;
    server_name app.ebudget.com;

    ssl_certificate /etc/ssl/certs/ebudget.crt;
    ssl_certificate_key /etc/ssl/private/ebudget.key;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;

    location / {
        proxy_pass http://ebudget_gateway;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

## Kubernetes Deployment

### 1. Namespace Setup

```bash
# Create namespace
kubectl apply -f k8s/namespace.yaml
```

`k8s/namespace.yaml`:

```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: ebudget
  labels:
    name: ebudget
    environment: production
```

### 2. Secrets Management

```bash
# Create secrets from .env
kubectl create secret generic ebudget-secrets \
  --from-literal=postgres-password='<password>' \
  --from-literal=redis-password='<password>' \
  --from-literal=jwt-secret='<secret>' \
  -n ebudget
```

`k8s/secrets.yaml`:

```yaml
apiVersion: v1
kind: Secret
metadata:
  name: ebudget-secrets
  namespace: ebudget
type: Opaque
data:
  postgres-password: <base64-encoded>
  redis-password: <base64-encoded>
  jwt-secret: <base64-encoded>
```

### 3. ConfigMap

`k8s/configmap.yaml`:

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: ebudget-config
  namespace: ebudget
data:
  SPRING_PROFILES_ACTIVE: "prod"
  CORS_ALLOWED_ORIGINS: "https://app.ebudget.com"
  LOG_LEVEL: "WARN"
```

### 4. PostgreSQL Deployment

`k8s/deployments/postgres.yaml`:

```yaml
apiVersion: v1
kind: PersistentVolumeClaim
metadata:
  name: postgres-pvc
  namespace: ebudget
spec:
  accessModes:
    - ReadWriteOnce
  resources:
    requests:
      storage: 20Gi
  storageClassName: standard

---
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: postgres
  namespace: ebudget
spec:
  serviceName: postgres
  replicas: 1
  selector:
    matchLabels:
      app: postgres
  template:
    metadata:
      labels:
        app: postgres
    spec:
      containers:
      - name: postgres
        image: postgres:17-alpine
        ports:
        - containerPort: 5432
        env:
        - name: POSTGRES_USER
          value: "postgres"
        - name: POSTGRES_PASSWORD
          valueFrom:
            secretKeyRef:
              name: ebudget-secrets
              key: postgres-password
        - name: PGDATA
          value: /var/lib/postgresql/data/pgdata
        volumeMounts:
        - name: postgres-storage
          mountPath: /var/lib/postgresql/data
        resources:
          requests:
            memory: "256Mi"
            cpu: "250m"
          limits:
            memory: "1Gi"
            cpu: "1000m"
        livenessProbe:
          exec:
            command:
            - pg_isready
            - -U
            - postgres
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          exec:
            command:
            - pg_isready
            - -U
            - postgres
          initialDelaySeconds: 5
          periodSeconds: 10
  volumeClaimTemplates:
  - metadata:
      name: postgres-storage
    spec:
      accessModes: [ "ReadWriteOnce" ]
      resources:
        requests:
          storage: 20Gi

---
apiVersion: v1
kind: Service
metadata:
  name: postgres
  namespace: ebudget
spec:
  selector:
    app: postgres
  ports:
  - port: 5432
    targetPort: 5432
  clusterIP: None
```

### 5. Gateway Deployment Example

`k8s/deployments/gateway.yaml`:

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: gateway-service
  namespace: ebudget
spec:
  replicas: 3
  selector:
    matchLabels:
      app: gateway-service
  template:
    metadata:
      labels:
        app: gateway-service
    spec:
      containers:
      - name: gateway
        image: ebudget/gateway-service:latest
        ports:
        - containerPort: 8222
        env:
        - name: SPRING_PROFILES_ACTIVE
          valueFrom:
            configMapKeyRef:
              name: ebudget-config
              key: SPRING_PROFILES_ACTIVE
        - name: JWT_SECRET
          valueFrom:
            secretKeyRef:
              name: ebudget-secrets
              key: jwt-secret
        - name: EUREKA_URL
          value: "http://discovery-server:8761/eureka/"
        resources:
          requests:
            memory: "512Mi"
            cpu: "250m"
          limits:
            memory: "1Gi"
            cpu: "1000m"
        livenessProbe:
          httpGet:
            path: /actuator/health/liveness
            port: 8222
          initialDelaySeconds: 60
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /actuator/health/readiness
            port: 8222
          initialDelaySeconds: 30
          periodSeconds: 10

---
apiVersion: v1
kind: Service
metadata:
  name: gateway-service
  namespace: ebudget
spec:
  selector:
    app: gateway-service
  ports:
  - port: 8222
    targetPort: 8222
  type: LoadBalancer
```

### 6. Horizontal Pod Autoscaling

```yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: gateway-service-hpa
  namespace: ebudget
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: gateway-service
  minReplicas: 2
  maxReplicas: 10
  metrics:
  - type: Resource
    resource:
      name: cpu
      target:
        type: Utilization
        averageUtilization: 70
  - type: Resource
    resource:
      name: memory
      target:
        type: Utilization
        averageUtilization: 80
```

### 7. Deploy All Services

```bash
# Apply all manifests
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/secrets.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/deployments/

# Check deployment status
kubectl get pods -n ebudget
kubectl get services -n ebudget

# View logs
kubectl logs -f deployment/gateway-service -n ebudget
```

## Cloud Provider Specific

### AWS EKS

```bash
# Create EKS cluster
eksctl create cluster \
  --name ebudget-cluster \
  --region us-east-1 \
  --nodegroup-name standard-workers \
  --node-type t3.medium \
  --nodes 3 \
  --nodes-min 2 \
  --nodes-max 5

# Configure kubectl
aws eks update-kubeconfig --region us-east-1 --name ebudget-cluster

# Deploy
kubectl apply -f k8s/
```

**AWS-specific services:**
- RDS for PostgreSQL
- ElastiCache for Redis
- ALB for Load Balancing
- ACM for SSL certificates
- Secrets Manager for secrets

### Azure AKS

```bash
# Create resource group
az group create --name ebudget-rg --location eastus

# Create AKS cluster
az aks create \
  --resource-group ebudget-rg \
  --name ebudget-cluster \
  --node-count 3 \
  --enable-addons monitoring \
  --generate-ssh-keys

# Get credentials
az aks get-credentials --resource-group ebudget-rg --name ebudget-cluster

# Deploy
kubectl apply -f k8s/
```

**Azure-specific services:**
- Azure Database for PostgreSQL
- Azure Cache for Redis
- Azure Load Balancer
- Azure Key Vault

### Google Cloud GKE

```bash
# Create GKE cluster
gcloud container clusters create ebudget-cluster \
  --zone us-central1-a \
  --num-nodes 3 \
  --machine-type n1-standard-2

# Get credentials
gcloud container clusters get-credentials ebudget-cluster --zone us-central1-a

# Deploy
kubectl apply -f k8s/
```

**GCP-specific services:**
- Cloud SQL for PostgreSQL
- Memorystore for Redis
- Cloud Load Balancing
- Secret Manager

## Database Setup

### PostgreSQL High Availability

#### Primary-Replica Setup

```yaml
# Primary database
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: postgres-primary
spec:
  # ... (see above)

# Read replicas
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: postgres-replica
spec:
  replicas: 2
  # Configure replication from primary
```

#### Database Initialization

```bash
# Run initialization script
kubectl exec -it postgres-0 -n ebudget -- psql -U postgres -f /scripts/init-databases.sql

# Create databases
kubectl exec -it postgres-0 -n ebudget -- psql -U postgres <<EOF
CREATE DATABASE user_db;
CREATE DATABASE center_db;
CREATE DATABASE budget_db;
CREATE DATABASE paymentorders_db;
EOF
```

### Database Migration

```bash
# Using Flyway/Liquibase in services
# Migrations run automatically on service startup

# Manual migration
kubectl exec -it budget-service-<pod> -n ebudget -- \
  ./mvnw flyway:migrate
```

## Security Hardening

### 1. Network Policies

`k8s/network-policy.yaml`:

```yaml
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: ebudget-network-policy
  namespace: ebudget
spec:
  podSelector: {}
  policyTypes:
  - Ingress
  - Egress
  ingress:
  - from:
    - namespaceSelector:
        matchLabels:
          name: ebudget
  egress:
  - to:
    - namespaceSelector:
        matchLabels:
          name: ebudget
  - to:
    - namespaceSelector:
        matchLabels:
          name: kube-system
    ports:
    - protocol: TCP
      port: 53
    - protocol: UDP
      port: 53
```

### 2. Pod Security Standards

```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: ebudget
  labels:
    pod-security.kubernetes.io/enforce: restricted
    pod-security.kubernetes.io/audit: restricted
    pod-security.kubernetes.io/warn: restricted
```

### 3. Service Mesh (Optional - Istio)

```bash
# Install Istio
istioctl install --set profile=production

# Enable sidecar injection
kubectl label namespace ebudget istio-injection=enabled

# Apply mTLS
kubectl apply -f - <<EOF
apiVersion: security.istio.io/v1beta1
kind: PeerAuthentication
metadata:
  name: default
  namespace: ebudget
spec:
  mtls:
    mode: STRICT
EOF
```

## Monitoring Setup

### Prometheus & Grafana

```bash
# Install Prometheus Operator
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm install prometheus prometheus-community/kube-prometheus-stack -n monitoring --create-namespace

# ServiceMonitor for eBudget services
kubectl apply -f - <<EOF
apiVersion: monitoring.coreos.com/v1
kind: ServiceMonitor
metadata:
  name: ebudget-services
  namespace: ebudget
spec:
  selector:
    matchLabels:
      app: ebudget
  endpoints:
  - port: http
    path: /actuator/prometheus
EOF
```

### ELK Stack

```bash
# Deploy ELK Stack
kubectl apply -f k8s/elk/

# Filebeat for log collection
kubectl apply -f k8s/elk/filebeat.yaml
```

### Health Checks Dashboard

Access Grafana:
```bash
kubectl port-forward -n monitoring svc/prometheus-grafana 3000:80
```

Default credentials: admin/prom-operator

## Backup & Recovery

### Database Backup

#### Automated Backup CronJob

`k8s/backup-cronjob.yaml`:

```yaml
apiVersion: batch/v1
kind: CronJob
metadata:
  name: postgres-backup
  namespace: ebudget
spec:
  schedule: "0 2 * * *"  # Daily at 2 AM
  jobTemplate:
    spec:
      template:
        spec:
          containers:
          - name: backup
            image: postgres:17-alpine
            command:
            - /bin/sh
            - -c
            - |
              pg_dumpall -h postgres -U postgres > /backups/backup-$(date +%Y%m%d-%H%M%S).sql
            env:
            - name: PGPASSWORD
              valueFrom:
                secretKeyRef:
                  name: ebudget-secrets
                  key: postgres-password
            volumeMounts:
            - name: backup-storage
              mountPath: /backups
          restartPolicy: OnFailure
          volumes:
          - name: backup-storage
            persistentVolumeClaim:
              claimName: backup-pvc
```

#### Manual Backup

```bash
# Backup all databases
kubectl exec -it postgres-0 -n ebudget -- \
  pg_dumpall -U postgres > backup-$(date +%Y%m%d).sql

# Backup specific database
kubectl exec -it postgres-0 -n ebudget -- \
  pg_dump -U postgres budget_db > budget-backup-$(date +%Y%m%d).sql
```

### Restore

```bash
# Restore all databases
cat backup-20240129.sql | kubectl exec -i postgres-0 -n ebudget -- \
  psql -U postgres

# Restore specific database
cat budget-backup-20240129.sql | kubectl exec -i postgres-0 -n ebudget -- \
  psql -U postgres -d budget_db
```

## Troubleshooting

### Pod Not Starting

```bash
# Describe pod
kubectl describe pod <pod-name> -n ebudget

# Check logs
kubectl logs <pod-name> -n ebudget

# Check events
kubectl get events -n ebudget --sort-by='.lastTimestamp'
```

### Service Connection Issues

```bash
# Test service connectivity
kubectl run -it --rm debug --image=curlimages/curl --restart=Never -n ebudget -- \
  curl http://gateway-service:8222/actuator/health

# Check service endpoints
kubectl get endpoints -n ebudget
```

### Database Connection Problems

```bash
# Test database connection
kubectl run -it --rm postgres-client --image=postgres:17-alpine --restart=Never -n ebudget -- \
  psql -h postgres -U postgres -c "SELECT version();"
```

### Performance Issues

```bash
# Check resource usage
kubectl top pods -n ebudget
kubectl top nodes

# Check HPA status
kubectl get hpa -n ebudget

# View metrics
kubectl describe hpa gateway-service-hpa -n ebudget
```

## Production Checklist

### Pre-Launch

- [ ] All services deployed and healthy
- [ ] Database backups configured and tested
- [ ] Monitoring and alerting configured
- [ ] Load testing completed
- [ ] Security scan passed
- [ ] SSL/TLS certificates installed
- [ ] DNS configured correctly
- [ ] CORS configured for production domains
- [ ] Rate limiting configured
- [ ] Logging configured and tested
- [ ] Disaster recovery plan documented
- [ ] Rollback procedure tested

### Post-Launch

- [ ] Monitor application logs
- [ ] Monitor system metrics
- [ ] Verify backups running
- [ ] Test health checks
- [ ] Verify alerting working
- [ ] Document any issues
- [ ] Plan for scaling

## Scaling Guidelines

### Recommended Resources Per Service

| Service | Min Replicas | Max Replicas | CPU Request | Memory Request | CPU Limit | Memory Limit |
|---------|--------------|--------------|-------------|----------------|-----------|--------------|
| Gateway | 2 | 10 | 250m | 512Mi | 1000m | 1Gi |
| User Service | 2 | 5 | 250m | 512Mi | 1000m | 1Gi |
| Budget Service | 2 | 8 | 500m | 1Gi | 2000m | 2Gi |
| Center Service | 2 | 5 | 250m | 512Mi | 1000m | 1Gi |
| Payment Orders | 2 | 5 | 250m | 512Mi | 1000m | 1Gi |

### Database Resources

| Component | CPU | Memory | Storage |
|-----------|-----|--------|---------|
| PostgreSQL | 2-4 cores | 4-8 GB | 50-100 GB |
| Redis | 1-2 cores | 2-4 GB | 10-20 GB |

---

**Deployment Support:** Contact DevOps team
**Last Updated:** January 2026
