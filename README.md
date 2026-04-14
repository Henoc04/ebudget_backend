# eBudget - Microservices Budget Management System

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.x-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2024.0.x-blue.svg)](https://spring.io/projects/spring-cloud)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-blue.svg)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-7-red.svg)](https://redis.io/)
[![Docker](https://img.shields.io/badge/Docker-Ready-blue.svg)](https://www.docker.com/)
[![License](https://img.shields.io/badge/License-Proprietary-red.svg)](LICENSE)

A comprehensive budget management system built with Spring Boot microservices architecture. This enterprise-grade application provides complete budget lifecycle management, from planning to execution, with full audit trails and version control.

## 🚀 Quick Links

- **[Quick Start Guide](QUICKSTART.md)** - Get started in 5 minutes
- **[Architecture Documentation](ARCHITECTURE.md)** - Detailed system design
- **[Deployment Guide](DEPLOYMENT.md)** - Production deployment instructions
- **[Changelog](CHANGELOG.md)** - Version history

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                         API Gateway                              │
│                        (Port: 8222)                              │
└─────────────────────────────────────────────────────────────────┘
                               │
       ┌───────────────┬───────┼───────┬───────────────┐
       │               │       │       │               │
       ▼               ▼       ▼       ▼               ▼
┌───────────┐   ┌───────────┐ ┌───────────┐ ┌─────────────────────┐
│   User    │   │  Center   │ │  Budget   │ │   Payment Orders    │
│  Service  │   │  Service  │◄│  Service  │◄│      Service        │
│(Port:8040)│   │(Port:8050)│ │(Port:8060)│ │    (Port:8070)      │
└───────────┘   └───────────┘ └───────────┘ └─────────────────────┘
       │               │           │               │
       └───────────────┴─────┬─────┴───────────────┘
                             │
              ┌──────────────┴──────────────┐
              ▼                             ▼
   ┌─────────────────────┐       ┌─────────────────────┐
   │     PostgreSQL      │       │       Redis         │
   │    (Port: 5432)     │       │    (Port: 6379)     │
   └─────────────────────┘       └─────────────────────┘
```

## Services

| Service | Port | Description |
|---------|------|-------------|
| Gateway | 8222 | API Gateway with JWT authentication and rate limiting |
| Config Server | 8888 | Centralized configuration management |
| Discovery Server | 8761 | Service registry (Eureka) |
| User Service | 8040 | User authentication and authorization |
| Center Service | 8050 | Cost center management |
| Budget Service | 8060 | Budget, activities, nomenclatures management |
| Payment Orders | 8070 | Payment orders and suppliers management |

## Tech Stack

- **Java 21**
- **Spring Boot 3.4.x**
- **Spring Cloud 2024.0.x**
- **PostgreSQL 17**
- **Redis 7** (caching & session management)
- **Docker & Docker Compose**
- **Kubernetes** (optional)
- **ELK Stack** (optional logging)

## Features

### Core Features
- **JWT Authentication** with custom User Service
- **Role-Based Access Control** (RBAC) with fine-grained permissions
- **Circuit Breaker** pattern with Resilience4j for fault tolerance
- **Centralized Configuration** with Config Server
- **Service Discovery** with Eureka
- **API Documentation** with OpenAPI/Swagger
- **Redis Caching** for improved performance
- **Audit Logging** for sensitive operations
- **Centralized Logging** with ELK Stack (optional)
- **Kubernetes** deployment ready

### Budget Management Features
- **Budget Versioning & History**: Complete audit trail of budget modifications
  - Track all changes with timestamps and user information
  - Compare different versions
  - Restore previous versions
  - Paginated history viewing
- **Nomenclature Proofs**: Document management for nomenclature justifications
  - Upload and manage proof documents
  - **Link proofs to one or multiple nomenclatures** (many-to-many relationship)
  - Track document metadata
  - Reusable proofs across different nomenclatures
- **Budget Status Workflow**: Manage budget lifecycle states
- **Multi-level Budget Structure**: Budget → Activity → Sub-Activity → Nomenclature
- **Budget Funding Sources**: Track multiple financing sources per budget
- **Recipe Management**: Revenue tracking and management

### Payment Orders Features
- **Supplier Management**: Complete supplier registry
  - Supplier information and contact details
  - Access control based on user roles
- **Payment Order Processing**: Create and manage payment orders
  - Link to budget nomenclatures
  - Track payment status
- **Supporting Documents**: Attach justification documents to payment orders
  - Document tracking and versioning
  - Secure document storage

### Security Features
- **Common Security Module**: Shared security components across microservices
- **JWT Token Validation**: Centralized at Gateway level
- **Permission-Based Authorization**: Fine-grained access control
- **CORS Configuration**: Centrally managed at API Gateway
- **Secure Inter-Service Communication**: Protected Feign clients

## Prerequisites

- Java 21+
- Maven 3.9+
- Docker & Docker Compose
- PostgreSQL 17 (or use Docker)

## Quick Start

### 1. Clone and Configure

```bash
# Clone the repository
git clone <repository-url>
cd ebudget

# Copy environment template
cp .env.example .env

# Edit .env with your configuration
```

### 2. Start with Docker Compose

```bash
# Start all services
docker-compose up -d

# Start with dev tools (includes pgAdmin)
docker-compose --profile dev up -d

# Check status
docker-compose ps

# View logs
docker-compose logs -f

# View logs for a specific service
docker-compose logs -f budget-service
```

### 3. Access Services

| Service | URL | Notes |
|---------|-----|-------|
| **API Gateway** | http://localhost:8222 | Main entry point for all API calls |
| **Eureka Dashboard** | http://localhost:8761 | Service registry and health monitoring |
| **Config Server** | http://localhost:8888 | Centralized configuration management |
| **PgAdmin** | http://localhost:5050 | Database management (requires `--profile dev`) |
| **Redis Commander** | http://localhost:8081 | Redis cache viewer (optional) |
| **Swagger UI (User)** | http://localhost:8040/swagger-ui.html | User authentication & authorization API |
| **Swagger UI (Center)** | http://localhost:8050/swagger-ui.html | Cost center management API |
| **Swagger UI (Budget)** | http://localhost:8060/swagger-ui.html | Budget, activities, nomenclatures API |
| **Swagger UI (Payment Orders)** | http://localhost:8070/swagger-ui.html | Payment orders & suppliers API |

#### PgAdmin Credentials (dev profile only)

- **Email**: `admin@ebudget.com` (or `PGADMIN_DEFAULT_EMAIL` in `.env`)
- **Password**: `admin` (or `PGADMIN_DEFAULT_PASSWORD` in `.env`)

## Environment Variables

Create a `.env` file from the `.env.example` template:

```bash
cp .env.example .env
```

### Required Variables

| Variable | Description | Default | Required |
|----------|-------------|---------|----------|
| `POSTGRES_USER` | Database username | postgres | Yes |
| `POSTGRES_PASSWORD` | Database password | - | **Yes** |
| `POSTGRES_PORT` | PostgreSQL port | 5432 | No |
| `JWT_SECRET` | Secret key for JWT signing (min 32 chars) | - | **Yes** |

### Optional Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `REDIS_PASSWORD` | Redis password | redispassword |
| `REDIS_PORT` | Redis port | 6379 |
| `JWT_ACCESS_EXPIRATION` | Access token expiration (ms) | 900000 (15 min) |
| `JWT_REFRESH_EXPIRATION` | Refresh token expiration (ms) | 604800000 (7 days) |
| `CORS_ALLOWED_ORIGINS` | Allowed CORS origins | http://localhost:4200 |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile (dev/prod) | native |
| `PGADMIN_DEFAULT_EMAIL` | PgAdmin login email | admin@ebudget.com |
| `PGADMIN_DEFAULT_PASSWORD` | PgAdmin login password | admin |
| `CONFIG_SERVER_PORT` | Config Server port | 8888 |
| `DISCOVERY_SERVER_PORT` | Eureka Server port | 8761 |
| `GATEWAY_SERVICE_PORT` | API Gateway port | 8222 |
| `USER_SERVICE_PORT` | User Service port | 8040 |
| `CENTER_SERVICE_PORT` | Center Service port | 8050 |
| `BUDGET_SERVICE_PORT` | Budget Service port | 8060 |
| `PAYMENTORDERS_SERVICE_PORT` | Payment Orders Service port | 8070 |

## API Documentation

### Authentication

All API endpoints require JWT authentication. Use the User Service to authenticate:

```bash
# Login - Get access token
curl -X POST "http://localhost:8222/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email": "user@example.com", "password": "password"}'

# Register a new user
curl -X POST "http://localhost:8222/api/v1/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"email": "user@example.com", "password": "password", "firstName": "John", "lastName": "Doe"}'

# Refresh token
curl -X POST "http://localhost:8222/api/v1/auth/refresh" \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "<refresh_token>"}'
```

### Example API Calls

#### Budget Management

```bash
# Get all budgets
curl -H "Authorization: Bearer <token>" http://localhost:8222/api/v1/budgets

# Create a budget
curl -X POST -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"year": 2024, "description": "Annual Budget", "centerId": 1, "businessComment": "Q1 Planning"}' \
  http://localhost:8222/api/v1/budgets

# Get budget by ID
curl -H "Authorization: Bearer <token>" http://localhost:8222/api/v1/budgets/1

# Get budgets by year
curl -H "Authorization: Bearer <token>" http://localhost:8222/api/v1/budgets/year/2024

# Change budget status
curl -X PUT -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"budgetId": 1, "newStatus": "SUBMITTED", "businessComment": "Ready for review"}' \
  http://localhost:8222/api/v1/budgets/status
```

#### Budget History & Versioning

```bash
# Get budget history
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/budgets/1/history

# Get paginated history
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/budgets/1/history/paginated?page=0&size=10

# Get specific version
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/budgets/1/history/version/2

# Compare two versions
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/budgets/1/history/compare?version1=1&version2=3

# Restore a previous version
curl -X POST -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/budgets/1/history/restore/2?businessComment=Reverting%20changes
```

#### Nomenclature Proofs

```bash
# Create a nomenclature proof (can be linked to multiple nomenclatures)
curl -X POST -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"nomenclatureIds": [1, 2, 3], "proofName": "Invoice", "description": "Shared vendor invoice"}' \
  http://localhost:8222/api/v1/proofs

# Get all proofs for a specific nomenclature
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/proofs/by-nomenclature/1

# Get proof by ID (shows all linked nomenclatures)
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/proofs/1

# Link an existing proof to additional nomenclatures
curl -X PUT -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"proofId": 1, "nomenclatureIds": [4, 5]}' \
  http://localhost:8222/api/v1/proofs/link
```

#### Center Management

```bash
# Get all centers
curl -H "Authorization: Bearer <token>" http://localhost:8222/api/v1/centers

# Create a center
curl -X POST -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"centerName": "HR Department", "description": "Human Resources"}' \
  http://localhost:8222/api/v1/centers
```

#### Supplier Management

```bash
# Get all suppliers
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/suppliers

# Create a supplier
curl -X POST -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name": "ABC Corp", "email": "contact@abc.com", "phone": "+1234567890"}' \
  http://localhost:8222/api/v1/suppliers

# Get supplier by ID
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/suppliers/1
```

#### Payment Orders

```bash
# Get all payment orders
curl -H "Authorization: Bearer <token>" \
  http://localhost:8222/api/v1/payment-orders

# Create a payment order
curl -X POST -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"supplierId": 1, "nomenclatureId": 1, "amount": 5000.00, "description": "Equipment purchase"}' \
  http://localhost:8222/api/v1/payment-orders
```

## Development

### Build Services

```bash
# Build all services at once (from root)
./mvnw clean package -DskipTests

# Build individual services
cd services/budget && ./mvnw clean package -DskipTests
cd services/center && ./mvnw clean package -DskipTests
cd services/user-service && ./mvnw clean package -DskipTests
cd services/payementorders && ./mvnw clean package -DskipTests
cd services/gateway && ./mvnw clean package -DskipTests
```

### Run Tests

```bash
# Run all tests
./mvnw test

# Run tests for specific services
./mvnw test -pl services/budget
./mvnw test -pl services/center
./mvnw test -pl services/user-service

# Run integration tests (requires Docker)
./mvnw verify -pl services/budget

# Run tests with coverage
./mvnw test jacoco:report
```

### Local Development

```bash
# Run a single service locally (example: budget service)
cd services/budget
./mvnw spring-boot:run

# Run with specific profile
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Debug mode (port 5005)
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005"
```

### Testing Authentication

Use the provided test scripts to verify authentication and CORS:

```bash
# Test authentication (Windows)
.\test-auth.ps1

# Test authentication (Linux/Mac)
./test-auth.sh

# Test CORS configuration
.\test-cors.ps1  # Windows
./test-cors.sh   # Linux/Mac
```

### Spring Profiles

| Profile | Description |
|---------|-------------|
| `dev` | Development with debug logging |
| `prod` | Production with optimized settings |
| `elk` | Enables ELK Stack logging |
| `k8s` | Kubernetes deployment |

## Production Deployment

### Docker Compose (Production)

```bash
# Use production compose file
docker-compose -f docker-compose.prod.yml up -d
```

### Kubernetes

```bash
# Apply all manifests
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/secrets.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/deployments/
```

### ELK Stack (Logging)

```bash
# Start ELK Stack
docker-compose -f docker-compose.elk.yml up -d

# Access Kibana
open http://localhost:5601
```

## API Endpoints Summary

All endpoints are accessed through the API Gateway at `http://localhost:8222`.

### User Service (`/api/v1/auth`, `/api/v1/users`)
- Authentication: Login, Register, Refresh Token, Logout
- User Management: CRUD operations, role assignment
- Role Management: Create/update roles and permissions

### Center Service (`/api/v1/centers`)
- Center Management: CRUD operations for cost centers
- Center-Budget associations

### Budget Service (`/api/v1/`)
- **Budgets** (`/budgets`): Full CRUD, search by year/status, status changes
- **Activities** (`/activities`): Activity management within budgets
- **Sub-Activities** (`/sub-activities`): Sub-activity management
- **Nomenclatures** (`/nomenclatures`): Budget line items
- **Nomenclature Categories** (`/nomenclature-categories`): Category management
- **Nomenclature Proofs** (`/proofs`): Document attachments with many-to-many relationship
  - One proof can be linked to multiple nomenclatures
  - One nomenclature can have multiple proofs
  - Reusable documentation across budget line items
- **Budget Funding** (`/budget-funding`): Financing sources
- **Recipes** (`/recipes`): Revenue tracking
- **Budget History** (`/budgets/{id}/history`): Version control and audit trail

### Payment Orders Service (`/api/v1/`)
- **Suppliers** (`/suppliers`): Supplier registry management
- **Payment Orders** (`/payment-orders`): Order creation and tracking
- **Supporting Documents** (`/supporting-documents`): Document management

## Project Structure

```
ebudget/
├── docker-compose.yml          # Development compose
├── docker-compose.prod.yml     # Production compose
├── docker-compose.elk.yml      # ELK Stack (optional)
├── .env.example                # Environment variables template
├── .env                        # Local environment (git-ignored)
├── init-databases.sql          # Database initialization script
├── pom.xml                     # Root Maven POM (parent)
│
├── k8s/                        # Kubernetes manifests
│   ├── namespace.yaml
│   ├── secrets.yaml
│   ├── configmap.yaml
│   └── deployments/
│
├── logstash/                   # Logstash configuration
│   ├── config/
│   └── pipeline/
│
└── services/
    ├── common-security/        # Shared security components
    │   ├── JWT validation
    │   ├── Permission evaluator
    │   └── Security utilities
    │
    ├── config-server/          # Spring Cloud Config Server
    │   └── src/main/resources/settings/
    │       ├── application.yml
    │       ├── budget-service.yml
    │       ├── center-service.yml
    │       ├── user-service.yml
    │       └── gateway-service.yml
    │
    ├── discovery/              # Eureka Server (service registry)
    │
    ├── gateway/                # API Gateway
    │   ├── JWT authentication filter
    │   ├── CORS configuration
    │   ├── Rate limiting
    │   └── Route configuration
    │
    ├── user-service/           # Authentication & User Management
    │   ├── User CRUD
    │   ├── Role & Permission management
    │   ├── JWT token generation
    │   └── Password encryption
    │
    ├── center/                 # Cost Center Management
    │   └── Center CRUD operations
    │
    ├── budget/                 # Budget Management (Core)
    │   ├── Budget lifecycle
    │   ├── Activity/Sub-Activity management
    │   ├── Nomenclature management
    │   ├── Budget history & versioning
    │   ├── Document proofs
    │   └── Feign client → Center Service
    │
    └── payementorders/         # Payment Orders Management
        ├── Supplier management
        ├── Payment order processing
        ├── Supporting documents
        ├── Feign client → Budget Service
        └── Feign client → Center Service
```

## Security

### Authentication & Authorization

- **JWT-based Authentication**: All API endpoints require valid JWT tokens
- **Role-Based Access Control (RBAC)**: Fine-grained permissions system
  - Roles: ADMIN, MANAGER, ACCOUNTANT, READER
  - Permissions: BUDGET_CREATE, BUDGET_READ, BUDGET_UPDATE, BUDGET_DELETE, etc.
- **Token Types**:
  - Access Token: Short-lived (15 minutes by default)
  - Refresh Token: Long-lived (7 days by default)
- **Common Security Module**: Shared security components across all microservices
  - JWT validation
  - Role extraction
  - Permission evaluation

### Security Best Practices

- All passwords and secrets externalized via environment variables
- **Never commit secrets to version control**
- HTTPS recommended for production
- Token rotation on refresh
- Secure inter-service communication with Feign clients
- Database credentials encrypted at rest

### CORS Configuration

**CORS is centrally managed at the API Gateway level**. All microservices have CORS disabled as external requests must pass through the Gateway.

For detailed CORS documentation, see:
- [Complete CORS Configuration Guide](services/gateway/CORS_CONFIGURATION.md)
- [CORS Fix Summary](CORS_FIX_SUMMARY.md)
- [Quick Reference](services/gateway/CORS_QUICK_REFERENCE.md)

**Quick CORS Setup:**

1. Configure allowed origins in `.env`:
   ```env
   # Development - allows all localhost ports
   CORS_ALLOWED_ORIGINS=http://localhost:*,http://127.0.0.1:*

   # Production - specify exact domains
   CORS_ALLOWED_ORIGINS=https://app.ebudget.com,https://admin.ebudget.com
   ```

2. Test CORS configuration:
   ```bash
   ./test-cors.sh   # Linux/Mac
   .\test-cors.ps1  # Windows PowerShell
   ```

## Performance & Optimization

### Caching Strategy
- **Redis**: Used for session management and frequently accessed data
- **Application-level caching**: Configured in Budget Service
  - Nomenclatures cached for faster retrieval
  - Budget summaries cached with TTL
- **Cache invalidation**: Automatic on updates

### Database Optimization
- **Connection pooling**: HikariCP with optimized settings
- **Indexes**: Strategic indexes on frequently queried columns
- **Lazy loading**: Hibernate configured for optimal fetch strategies
- **Batch operations**: Batch inserts/updates where applicable

### API Performance
- **Pagination**: All list endpoints support pagination
- **Projection**: DTOs to minimize data transfer
- **Asynchronous processing**: For long-running operations
- **Compression**: GZIP compression enabled

## Monitoring & Observability

### Health Checks

Each service exposes Spring Boot Actuator endpoints:
- `/actuator/health` - Overall health status
- `/actuator/health/liveness` - Kubernetes liveness probe
- `/actuator/health/readiness` - Kubernetes readiness probe
- `/actuator/info` - Service information
- `/actuator/metrics` - Prometheus-compatible metrics

### Service Discovery
- **Eureka Dashboard**: http://localhost:8761
  - View all registered services
  - Check instance status
  - Monitor heartbeats

### Circuit Breaker & Fault Tolerance

Services use Resilience4j for fault tolerance:
- **Circuit Breaker**: Prevents cascading failures
  - Automatically opens on repeated failures
  - Half-open state for testing recovery
- **Retry**: Automatic retry with exponential backoff
- **Fallback**: Graceful degradation when services unavailable
- **Timeout**: Request timeouts to prevent hanging

### Logging

- **Structured logging**: JSON format for easy parsing
- **Log levels**: Configurable per service and package
- **Correlation IDs**: Request tracing across services
- **ELK Stack** (optional):
  - Elasticsearch: Log storage and search
  - Logstash: Log aggregation
  - Kibana: Log visualization

### Distributed Tracing (Optional)
- **Zipkin**: Distributed request tracing
- Trace requests across microservices
- Identify performance bottlenecks

## Troubleshooting

### Common Issues

#### Authentication Failed / 401 Unauthorized
Ensure you have a valid JWT token:
```bash
# Get a token
curl -X POST http://localhost:8222/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "admin@ebudget.com", "password": "password"}'

# Use the token in subsequent requests
curl -H "Authorization: Bearer <your-token>" \
  http://localhost:8222/api/v1/budgets
```

#### CORS Errors in Browser
Check CORS configuration in `.env`:
```bash
# For local development, allow all localhost ports
CORS_ALLOWED_ORIGINS=http://localhost:*
```
Then restart the gateway service:
```bash
docker-compose restart gateway-service
```

#### PgAdmin not visible
PgAdmin runs only with the `dev` profile:
```bash
docker-compose --profile dev up -d
```

#### Zipkin connection errors
Non-blocking warning. To add Zipkin for distributed tracing:
```bash
docker-compose -f docker-compose.elk.yml up -d zipkin
```

#### Service not registering with Eureka
Ensure the Discovery Server is healthy before starting other services:
```bash
docker-compose up -d config-server discovery-server
# Wait 30-60 seconds, then start other services
docker-compose up -d
```

#### Database connection issues
Check PostgreSQL is running and databases are initialized:
```bash
docker-compose logs postgres
docker exec -it ms_postgres psql -U postgres -c "\l"
```

#### Redis connection failed
Verify Redis is running and password is correct:
```bash
docker-compose logs redis
docker exec -it ms_redis redis-cli -a ${REDIS_PASSWORD} ping
```

#### Config Server connection refused
Services may fail if Config Server isn't ready. Check health:
```bash
curl http://localhost:8888/actuator/health
```

#### Port Already in Use
If a port is already in use, change it in `.env`:
```env
GATEWAY_SERVICE_PORT=8223  # Changed from 8222
```

#### JWT Secret Not Set
Error: "JWT secret must be at least 32 characters"
Solution: Set a strong JWT secret in `.env`:
```env
JWT_SECRET=your-super-secret-key-minimum-32-characters-long
```

### Useful Commands

```bash
# Rebuild a specific service
docker-compose build --no-cache budget-service

# Restart a specific service
docker-compose restart budget-service

# View real-time logs
docker-compose logs -f --tail=100

# Remove all containers and volumes (clean start)
docker-compose down -v

# Check service health
docker-compose ps
```

## Testing Strategy

### Unit Tests
- **JUnit 5**: Core testing framework
- **Mockito**: Mocking dependencies
- **AssertJ**: Fluent assertions
- **Coverage target**: 80%+ for critical business logic

### Integration Tests
- **Testcontainers**: Docker-based integration tests
- **@SpringBootTest**: Full application context tests
- **Database**: PostgreSQL test container
- **Redis**: Redis test container

### Test Structure
```
src/test/java/
├── controller/          # Controller layer tests
│   ├── Unit tests with MockMvc
│   └── Integration tests
├── service/             # Service layer tests
│   ├── Unit tests with mocked repositories
│   └── Integration tests with real DB
└── repository/          # Repository layer tests
    └── Integration tests with test data
```

### Running Tests
```bash
# All tests
./mvnw test

# Specific service
./mvnw test -pl services/budget

# Integration tests only
./mvnw verify -Dtest.groups=integration

# With coverage report
./mvnw test jacoco:report
# Report: target/site/jacoco/index.html
```

## Code Quality

### Code Style
- **Java Code Conventions**: Standard Java naming and style
- **Formatting**: Consistent indentation (4 spaces)
- **Lombok**: Reduce boilerplate (use sparingly)
- **Documentation**: Javadoc for public APIs

### Best Practices
- **SOLID principles**: Follow object-oriented design principles
- **DRY**: Don't Repeat Yourself
- **Separation of Concerns**: Clear layer boundaries
- **Dependency Injection**: Constructor injection preferred
- **Immutability**: Use immutable objects where possible
- **Validation**: Bean Validation (JSR-380) for DTOs

## Contributing

### Development Workflow

1. **Create a feature branch**
   ```bash
   git checkout -b feature/your-feature-name
   ```

2. **Make your changes**
   - Follow code style guidelines
   - Write tests for new features
   - Update documentation

3. **Run quality checks**
   ```bash
   # Run tests
   ./mvnw test

   # Check code style (if configured)
   ./mvnw checkstyle:check

   # Build all services
   ./mvnw clean package
   ```

4. **Commit your changes**
   ```bash
   git add .
   git commit -m "feat: add new feature description"
   ```

   **Commit message format:**
   - `feat:` New feature
   - `fix:` Bug fix
   - `docs:` Documentation changes
   - `refactor:` Code refactoring
   - `test:` Test changes
   - `chore:` Build/config changes

5. **Push and create pull request**
   ```bash
   git push origin feature/your-feature-name
   ```

### Code Review Checklist
- [ ] Tests pass locally
- [ ] Code follows style guidelines
- [ ] Documentation updated
- [ ] No hardcoded secrets or credentials
- [ ] Error handling implemented
- [ ] Logging added for debugging
- [ ] Performance considered
- [ ] Security reviewed

## Key Features Highlight

### 📎 Many-to-Many Proof-Nomenclature Relationship

One of eBudget's powerful features is the **flexible proof document management system**:

**The Problem:**
Traditional budget systems require uploading the same invoice or receipt multiple times when it covers multiple expense categories.

**eBudget's Solution:**
- **One proof, many nomenclatures**: Upload a document once and link it to multiple budget line items
- **Bidirectional**: One nomenclature can also have multiple proofs
- **Reusable**: Update the proof once, all linked nomenclatures reflect the change
- **Efficient**: No document duplication, optimized storage

**Real-World Example:**
```
Vendor Invoice #12345 ($25,000)
├─ Office Supplies (Nomenclature #101) - $5,000
├─ Computer Equipment (Nomenclature #102) - $15,000
└─ Software Licenses (Nomenclature #103) - $5,000

Result: One proof document linked to 3 nomenclatures
```

**API Usage:**
```bash
# Link one proof to multiple nomenclatures
POST /api/v1/proofs
{
  "nomenclatureIds": [101, 102, 103],
  "proofName": "Invoice-12345.pdf",
  "description": "Vendor equipment purchase"
}
```

This approach ensures better document management, reduces storage costs, and maintains a clear audit trail.

---

## Frequently Asked Questions (FAQ)

### General Questions

**Q: What databases are created automatically?**
A: The `init-databases.sql` script creates: `user_db`, `center_db`, `budget_db`, and `paymentorders_db`.

**Q: Can I run services individually without Docker?**
A: Yes, but you need PostgreSQL and Redis running. Update `application.yml` with local connection details.

**Q: How do I add a new user with admin role?**
A: Use the `/api/v1/auth/register` endpoint, then update the user's role in the database or via the User Service API.

**Q: What's the default admin credentials?**
A: No default admin exists. Register the first user and manually assign admin role in the database.

### Technical Questions

**Q: Why are services not registering with Eureka?**
A: Ensure Config Server and Discovery Server are healthy before starting application services. Check logs for connection errors.

**Q: How do I reset all data?**
A: Run `docker-compose down -v` to remove all volumes and data, then `docker-compose up -d` to start fresh.

**Q: Can I change the database from PostgreSQL?**
A: Yes, but you'll need to update dependencies and configuration in each service's `pom.xml` and `application.yml`.

**Q: How do I enable HTTPS?**
A: Configure SSL certificates in the Gateway service. See Spring Boot SSL configuration documentation.

**Q: What's the performance capacity?**
A: Depends on infrastructure. The architecture supports horizontal scaling through container orchestration (Kubernetes).

### Development Questions

**Q: How do I debug a specific service?**
A: Run the service locally with debug flags: `./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005"`

**Q: Where are the logs stored?**
A: Container logs: `docker-compose logs -f <service-name>`. For persistent logs, configure volume mounts.

**Q: How do I add a new microservice?**
A:
1. Create service directory in `services/`
2. Add Maven module with parent POM reference
3. Configure Eureka client
4. Add to `docker-compose.yml`
5. Update Gateway routes

## Roadmap

### Planned Features

#### Phase 1 - Core Enhancements
- [ ] Notification system (email/SMS)
- [ ] Budget approval workflow
- [ ] Document upload to cloud storage (S3/Azure Blob)
- [ ] Advanced reporting and analytics
- [ ] Budget forecasting and predictions

#### Phase 2 - Advanced Features
- [ ] Multi-currency support
- [ ] Budget templates
- [ ] Recurring budget line items
- [ ] Budget comparison tools
- [ ] Export to Excel/PDF

#### Phase 3 - Enterprise Features
- [ ] Webhook integrations
- [ ] External accounting system integration
- [ ] Mobile API optimization
- [ ] Real-time budget dashboard (WebSocket)
- [ ] AI-powered budget recommendations

#### Phase 4 - DevOps & Infrastructure
- [ ] Prometheus & Grafana monitoring
- [ ] Automated backup and restore
- [ ] Multi-region deployment
- [ ] Disaster recovery setup
- [ ] Performance optimization

### Recent Updates

**v1.0.0** (Current)
- ✅ JWT authentication with User Service
- ✅ Budget versioning and history
- ✅ Nomenclature proofs management
- ✅ Payment orders and suppliers
- ✅ Role-based access control
- ✅ Redis caching
- ✅ Circuit breaker patterns
- ✅ Docker Compose setup
- ✅ Kubernetes manifests

## Additional Documentation

### Core Documentation
- [Quick Start Guide](QUICKSTART.md) - Get running in 5 minutes
- [Architecture Documentation](ARCHITECTURE.md) - Detailed system architecture and design
- [Deployment Guide](DEPLOYMENT.md) - Production deployment (Docker Compose, Kubernetes, Cloud)
- [Changelog](CHANGELOG.md) - Version history and release notes

### Configuration Guides
- [CORS Configuration Guide](services/gateway/CORS_CONFIGURATION.md) - Complete CORS setup
- [CORS Quick Reference](services/gateway/CORS_QUICK_REFERENCE.md) - Quick CORS commands

### Implementation Details
- [Authentication Harmonization Guide](HARMONISATION_AUTHENTICATION.md) - Auth implementation
- [Authentication Fix Details](AUTHENTICATION_FIX.md) - Auth troubleshooting
- [Final Solution Summary](FINAL_SOLUTION.md) - Project completion summary

## Support

For issues, questions, or contributions:
1. Check the [FAQ](#frequently-asked-questions-faq) section
2. Review existing documentation
3. Check Docker logs: `docker-compose logs -f`
4. Contact the development team

## License

Proprietary - All rights reserved

---

**Built with ❤️ using Spring Boot and modern microservices patterns**
