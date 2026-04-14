# eBudget - Quick Start Guide

Get eBudget running in less than 5 minutes!

## Prerequisites

- Docker & Docker Compose installed
- At least 4GB RAM available
- Ports 5432, 6379, 8222, 8761, 8888 available

## 1. Clone & Configure (1 minute)

```bash
# Clone repository
git clone <repository-url>
cd ebudget

# Copy environment file
cp .env.example .env

# Edit .env and set required variables
# CRITICAL: Set POSTGRES_PASSWORD and JWT_SECRET
```

**Required in .env:**
```env
POSTGRES_PASSWORD=your_secure_password
JWT_SECRET=your-super-secret-key-at-least-32-characters-long
```

## 2. Start Services (3 minutes)

```bash
# Start all services
docker-compose up -d

# Check status (wait until all healthy)
docker-compose ps

# View logs
docker-compose logs -f
```

**Service Start Order:**
1. Infrastructure (PostgreSQL, Redis) - ~20 seconds
2. Config & Discovery - ~30 seconds
3. User Service - ~30 seconds
4. Business Services - ~40 seconds
5. Gateway - ~20 seconds

**Total startup time:** ~2-3 minutes

## 3. Verify Installation (1 minute)

```bash
# Check Eureka Dashboard
# Open: http://localhost:8761
# Should see all services registered

# Health check
curl http://localhost:8222/actuator/health
# Should return: {"status":"UP"}
```

## 4. Test Authentication

### Register First User

```bash
curl -X POST http://localhost:8222/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@ebudget.com",
    "password": "Admin123!",
    "firstName": "Admin",
    "lastName": "User"
  }'
```

### Login

```bash
curl -X POST http://localhost:8222/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@ebudget.com",
    "password": "Admin123!"
  }'
```

**Response:**
```json
{
  "accessToken": "eyJhbGc...",
  "refreshToken": "eyJhbGc...",
  "tokenType": "Bearer",
  "expiresIn": 900000
}
```

### Use API

```bash
# Save your token
TOKEN="your-access-token-here"

# Get all budgets
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8222/api/v1/budgets

# Create a center
curl -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"centerName": "IT Department", "description": "Technology"}' \
  http://localhost:8222/api/v1/centers

# Create a budget
curl -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"year": 2024, "description": "Annual Budget", "centerId": 1}' \
  http://localhost:8222/api/v1/budgets
```

## Access Points

| Service | URL | Description |
|---------|-----|-------------|
| **API Gateway** | http://localhost:8222 | Main API entry point |
| **Eureka Dashboard** | http://localhost:8761 | Service registry |
| **Swagger - User** | http://localhost:8040/swagger-ui.html | User API docs |
| **Swagger - Budget** | http://localhost:8060/swagger-ui.html | Budget API docs |
| **Swagger - Center** | http://localhost:8050/swagger-ui.html | Center API docs |
| **Swagger - Orders** | http://localhost:8070/swagger-ui.html | Payment API docs |

## Development Profile

For development with PgAdmin:

```bash
# Start with dev profile
docker-compose --profile dev up -d

# Access PgAdmin
# URL: http://localhost:5050
# Email: admin@ebudget.com
# Password: admin
```

## Common Commands

```bash
# View logs
docker-compose logs -f [service-name]

# Restart a service
docker-compose restart budget-service

# Stop all services
docker-compose down

# Clean restart (removes data)
docker-compose down -v
docker-compose up -d

# Rebuild specific service
docker-compose build --no-cache budget-service
docker-compose up -d budget-service
```

## Test Scripts

**Windows:**
```powershell
# Test authentication
.\test-auth.ps1

# Test CORS
.\test-cors.ps1
```

**Linux/Mac:**
```bash
# Test authentication
./test-auth.sh

# Test CORS
./test-cors.sh
```

## Troubleshooting Quick Fixes

### Services Not Starting

```bash
# Check logs
docker-compose logs

# Ensure ports are free
netstat -an | grep "8222\|8761\|5432\|6379"

# Start infrastructure first
docker-compose up -d postgres redis config-server discovery-server
# Wait 30 seconds
docker-compose up -d
```

### Authentication Fails

```bash
# Check JWT_SECRET is set in .env
grep JWT_SECRET .env

# Restart user service and gateway
docker-compose restart user-service gateway-service
```

### Database Connection Error

```bash
# Check postgres is healthy
docker-compose ps postgres

# Check databases created
docker exec -it ms_postgres psql -U postgres -c "\l"

# Restart services
docker-compose restart budget-service center-service
```

### Port Already in Use

Edit `.env` and change port:
```env
GATEWAY_SERVICE_PORT=8223  # Changed from 8222
```

Then restart:
```bash
docker-compose down
docker-compose up -d
```

## Next Steps

1. **Read Full Documentation:** [README.md](README.md)
2. **Understand Architecture:** [ARCHITECTURE.md](ARCHITECTURE.md)
3. **Review API Docs:** Open Swagger UI for each service
4. **Configure CORS:** See [CORS Configuration](services/gateway/CORS_CONFIGURATION.md)
5. **Run Tests:** `./mvnw test`

## Quick API Examples

### Budget Workflow

```bash
# 1. Create Center
CENTER_ID=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"centerName":"Finance","description":"Finance Dept"}' \
  http://localhost:8222/api/v1/centers | jq -r '.id')

# 2. Create Budget
BUDGET_ID=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"year\":2024,\"description\":\"Q1 Budget\",\"centerId\":$CENTER_ID}" \
  http://localhost:8222/api/v1/budgets | jq -r '.id')

# 3. Create Nomenclatures (budget line items)
NOMENCLATURE_ID_1=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"budgetId":'$BUDGET_ID',"name":"Office Supplies","amount":5000}' \
  http://localhost:8222/api/v1/nomenclatures | jq -r '.id')

NOMENCLATURE_ID_2=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"budgetId":'$BUDGET_ID',"name":"Equipment","amount":15000}' \
  http://localhost:8222/api/v1/nomenclatures | jq -r '.id')

# 4. Create Proof (can be linked to multiple nomenclatures)
PROOF_ID=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"nomenclatureIds\":[$NOMENCLATURE_ID_1,$NOMENCLATURE_ID_2],\"proofName\":\"Invoice-2024-001\",\"description\":\"Shared invoice\"}" \
  http://localhost:8222/api/v1/proofs | jq -r '.id')

# 5. View Budget
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8222/api/v1/budgets/$BUDGET_ID

# 6. View Budget History
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8222/api/v1/budgets/$BUDGET_ID/history

# 7. View Proof (shows all linked nomenclatures)
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8222/api/v1/proofs/$PROOF_ID
```

### Supplier & Payment Order

```bash
# 1. Create Supplier
SUPPLIER_ID=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Acme Corp","email":"acme@example.com"}' \
  http://localhost:8222/api/v1/suppliers | jq -r '.id')

# 2. Create Payment Order
curl -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"supplierId\":$SUPPLIER_ID,\"amount\":5000}" \
  http://localhost:8222/api/v1/payment-orders
```

## Development Tips

### Local Service Development

```bash
# Run a service locally (without Docker)
cd services/budget
./mvnw spring-boot:run

# Debug mode (port 5005)
./mvnw spring-boot:run \
  -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005"
```

### Build & Test

```bash
# Build all services
./mvnw clean package -DskipTests

# Run tests
./mvnw test

# Run specific service tests
./mvnw test -pl services/budget

# Build Docker image
cd services/budget
docker build -t ebudget/budget-service:latest .
```

## Environment Variables Reference

**Minimum Required:**
```env
POSTGRES_PASSWORD=<your-password>
JWT_SECRET=<min-32-characters>
```

**Recommended Development:**
```env
POSTGRES_PASSWORD=devpassword123
JWT_SECRET=dev-secret-key-at-least-32-characters-long-for-jwt
CORS_ALLOWED_ORIGINS=http://localhost:*
SPRING_PROFILES_ACTIVE=native
```

**Production Settings:**
```env
POSTGRES_PASSWORD=<strong-password>
JWT_SECRET=<generated-secret-64-chars>
CORS_ALLOWED_ORIGINS=https://app.yourdomain.com
SPRING_PROFILES_ACTIVE=prod
JWT_ACCESS_EXPIRATION=900000
JWT_REFRESH_EXPIRATION=604800000
```

## Support

- **Documentation:** See [README.md](README.md)
- **Architecture:** See [ARCHITECTURE.md](ARCHITECTURE.md)
- **Issues:** Check logs with `docker-compose logs -f`

## Key Features to Test

### Many-to-Many Proof-Nomenclature Relationship

One of the key features is the ability to link a single proof document to multiple nomenclatures (budget line items):

```
Example Scenario:
─────────────────
You have a vendor invoice that covers multiple expense categories:
- Office supplies: $2,000
- Equipment: $8,000
- Software licenses: $1,500

Instead of uploading the same invoice 3 times, you can:
1. Create one proof document (the invoice)
2. Link it to all three nomenclatures
3. Update the proof once, and all nomenclatures reflect the change

Benefits:
✓ No document duplication
✓ Single source of truth
✓ Efficient storage
✓ Easy audit trail
```

**Test it:**
```bash
# Create multiple nomenclatures
NOM1=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -d '{"name":"Office Supplies","amount":2000}' \
  http://localhost:8222/api/v1/nomenclatures | jq -r '.id')

NOM2=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -d '{"name":"Equipment","amount":8000}' \
  http://localhost:8222/api/v1/nomenclatures | jq -r '.id')

NOM3=$(curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -d '{"name":"Software","amount":1500}' \
  http://localhost:8222/api/v1/nomenclatures | jq -r '.id')

# Create one proof linked to all three
curl -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"nomenclatureIds\":[$NOM1,$NOM2,$NOM3],\"proofName\":\"Vendor Invoice\",\"description\":\"Shared invoice\"}" \
  http://localhost:8222/api/v1/proofs
```

## Success Checklist

- [ ] All services show "UP" in Eureka (http://localhost:8761)
- [ ] Can register a user
- [ ] Can login and receive JWT token
- [ ] Can create a center
- [ ] Can create a budget
- [ ] Can create nomenclatures
- [ ] Can link one proof to multiple nomenclatures
- [ ] Swagger UI accessible for all services

---

**You're ready to go!** 🚀

For detailed information, see the complete [README.md](README.md) and [ARCHITECTURE.md](ARCHITECTURE.md).
