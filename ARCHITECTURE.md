# eBudget - Architecture Documentation

## Table of Contents
1. [System Overview](#system-overview)
2. [Microservices Architecture](#microservices-architecture)
3. [Technology Stack](#technology-stack)
4. [Data Architecture](#data-architecture)
5. [Security Architecture](#security-architecture)
6. [Communication Patterns](#communication-patterns)
7. [Deployment Architecture](#deployment-architecture)

## System Overview

eBudget is a microservices-based budget management system designed for scalability, maintainability, and resilience. The system follows cloud-native principles and implements industry best practices for distributed systems.

### Key Design Principles

1. **Single Responsibility**: Each microservice handles a specific business domain
2. **Loose Coupling**: Services communicate through well-defined APIs
3. **High Cohesion**: Related functionality grouped within services
4. **Fault Tolerance**: Circuit breakers and fallbacks prevent cascading failures
5. **Security First**: JWT authentication and role-based access control
6. **Observability**: Comprehensive logging and monitoring

## Microservices Architecture

### Service Catalog

```
┌─────────────────────────────────────────────────────────────────┐
│                         API Gateway (8222)                       │
│              - JWT Validation                                    │
│              - CORS Configuration                                │
│              - Rate Limiting                                     │
│              - Routing & Load Balancing                          │
└───────────────────────────┬─────────────────────────────────────┘
                            │
        ┌───────────────────┼───────────────────┐
        │                   │                   │
        ▼                   ▼                   ▼
┌───────────────┐   ┌───────────────┐   ┌───────────────┐
│ Config Server │   │ Discovery     │   │ Common        │
│   (8888)      │   │ (Eureka-8761) │   │ Security      │
│               │   │               │   │ Module        │
└───────────────┘   └───────────────┘   └───────────────┘
                            │
        ┌───────────────────┼───────────────────┬───────────────┐
        │                   │                   │               │
        ▼                   ▼                   ▼               ▼
┌───────────────┐   ┌───────────────┐   ┌───────────────┐   ┌───────────────┐
│ User Service  │   │ Center        │   │ Budget        │   │ Payment       │
│   (8040)      │   │ Service       │   │ Service       │   │ Orders        │
│               │   │   (8050)      │   │   (8060)      │   │ Service       │
│ - Auth        │   │               │   │               │   │   (8070)      │
│ - Users       │   │ - Centers     │   │ - Budgets     │   │               │
│ - Roles       │   │ - Depts       │   │ - Activities  │   │ - Orders      │
│ - Permissions │   │               │   │ - Nomenclature│   │ - Suppliers   │
│               │   │               │   │ - Proofs      │   │ - Documents   │
│               │   │               │   │ - History     │   │               │
└───────┬───────┘   └───────┬───────┘   └───────┬───────┘   └───────┬───────┘
        │                   │                   │                   │
        │                   └───────────┬───────┴───────────────────┘
        │                               │
        └───────────────────────────────┼───────────────────────────┐
                                        ▼                           ▼
                              ┌─────────────────────┐   ┌─────────────────────┐
                              │   PostgreSQL (5432) │   │    Redis (6379)     │
                              │   - user_db         │   │    - Sessions       │
                              │   - center_db       │   │    - Cache          │
                              │   - budget_db       │   │                     │
                              │   - paymentorders_db│   │                     │
                              └─────────────────────┘   └─────────────────────┘
```

### Service Responsibilities

#### Infrastructure Services

**1. Config Server (Port 8888)**
- Centralized configuration management
- Git-based or native file system configuration
- Dynamic configuration updates
- Environment-specific configurations

**2. Discovery Server (Port 8761)**
- Service registry (Eureka)
- Health monitoring
- Load balancing metadata
- Service instance management

**3. API Gateway (Port 8222)**
- Single entry point for all clients
- JWT token validation
- Request routing
- Rate limiting
- CORS handling
- Request/response transformation

**4. Common Security Module**
- Shared security components
- JWT utilities
- Permission evaluator
- Security configuration templates

#### Business Services

**1. User Service (Port 8040)**

**Responsibilities:**
- User authentication (login/logout)
- User registration
- JWT token generation and validation
- Role and permission management
- User profile management

**Key Endpoints:**
- `POST /api/v1/auth/login` - User login
- `POST /api/v1/auth/register` - User registration
- `POST /api/v1/auth/refresh` - Token refresh
- `GET /api/v1/users` - List users
- `POST /api/v1/roles` - Create role

**Database:** `user_db`

**2. Center Service (Port 8050)**

**Responsibilities:**
- Cost center management
- Department structure
- Center hierarchies
- Center-budget associations

**Key Endpoints:**
- `GET /api/v1/centers` - List all centers
- `POST /api/v1/centers` - Create center
- `GET /api/v1/centers/{id}` - Get center details
- `PUT /api/v1/centers` - Update center

**Database:** `center_db`

**Dependencies:**
- User Service (for authentication)

**3. Budget Service (Port 8060)**

**Responsibilities:**
- Budget lifecycle management
- Activity and sub-activity management
- Nomenclature (line items) management
- Budget history and versioning
- Nomenclature proof documents (many-to-many with nomenclatures)
- Budget funding sources
- Recipe (revenue) management

**Key Endpoints:**
- `GET /api/v1/budgets` - List budgets
- `POST /api/v1/budgets` - Create budget
- `GET /api/v1/budgets/{id}/history` - Budget history
- `POST /api/v1/budgets/{id}/history/restore/{version}` - Restore version
- `GET /api/v1/proofs` - List proofs
- `POST /api/v1/activities` - Create activity
- `POST /api/v1/nomenclatures` - Create nomenclature

**Database:** `budget_db`

**Dependencies:**
- User Service (authentication)
- Center Service (cost centers via Feign)

**4. Payment Orders Service (Port 8070)**

**Responsibilities:**
- Supplier registry
- Payment order creation and tracking
- Supporting document management
- Order-budget linkage

**Key Endpoints:**
- `GET /api/v1/suppliers` - List suppliers
- `POST /api/v1/suppliers` - Create supplier
- `GET /api/v1/payment-orders` - List orders
- `POST /api/v1/payment-orders` - Create order

**Database:** `paymentorders_db`

**Dependencies:**
- User Service (authentication)
- Budget Service (nomenclatures via Feign)
- Center Service (centers via Feign)

## Technology Stack

### Backend Framework
- **Java 21**: Latest LTS version with modern language features
- **Spring Boot 3.4.x**: Application framework
- **Spring Cloud 2024.0.x**: Microservices toolkit

### Microservices Components
- **Spring Cloud Netflix Eureka**: Service discovery
- **Spring Cloud Gateway**: API Gateway
- **Spring Cloud Config**: Centralized configuration
- **Spring Cloud OpenFeign**: Declarative REST clients
- **Resilience4j**: Circuit breaker and fault tolerance

### Data Layer
- **PostgreSQL 17**: Primary database
- **Hibernate/JPA**: ORM framework
- **HikariCP**: Connection pooling
- **Flyway/Liquibase**: Database migrations
- **Redis 7**: Caching and session management

### Security
- **Spring Security**: Security framework
- **JWT (jjwt)**: Token-based authentication
- **BCrypt**: Password hashing
- **OAuth2 Resource Server**: Token validation

### Observability
- **Spring Boot Actuator**: Health checks and metrics
- **Logback**: Logging framework
- **ELK Stack** (optional): Centralized logging
- **Zipkin** (optional): Distributed tracing

### DevOps
- **Docker**: Containerization
- **Docker Compose**: Local orchestration
- **Kubernetes**: Production orchestration
- **Maven**: Build tool

## Data Architecture

### Database Schema Design

#### Multi-Database Strategy
Each microservice has its own database to ensure data independence and service autonomy.

```
┌─────────────────────┐
│      user_db        │
├─────────────────────┤
│ - users             │
│ - roles             │
│ - permissions       │
│ - role_permissions  │
│ - user_roles        │
│ - refresh_tokens    │
└─────────────────────┘

┌─────────────────────┐
│     center_db       │
├─────────────────────┤
│ - centers           │
│ - departments       │
└─────────────────────┘

┌─────────────────────┐
│     budget_db       │
├─────────────────────┤
│ - budgets           │
│ - budget_history    │
│ - activities        │
│ - sub_activities    │
│ - nomenclatures     │
│ - nomenclature_cat  │
│ - nomenclature_proof│
│ - proof_nomenclature│ (junction table: many-to-many)
│ - budget_funding    │
│ - recipes           │
└─────────────────────┘

┌─────────────────────┐
│  paymentorders_db   │
├─────────────────────┤
│ - suppliers         │
│ - payment_orders    │
│ - supporting_docs   │
└─────────────────────┘
```

### Key Design Patterns

#### 1. Database Per Service
- Each service owns its data
- No direct database access between services
- Data consistency through events or API calls

#### 2. Versioning & Audit Trail
- Budget history tracks all changes
- Snapshot-based versioning
- Restore capability to previous versions

#### 3. Soft Deletes
- Records marked as deleted, not physically removed
- Supports audit requirements
- Enables recovery

#### 4. Many-to-Many Relationships
- **Nomenclature Proofs**: A proof document can be linked to multiple nomenclatures
- Junction table `proof_nomenclature` manages the many-to-many relationship
- Benefits:
  - Reusable documentation across budget line items
  - Single proof update reflects on all linked nomenclatures
  - Efficient storage (no document duplication)
- Example: One invoice can justify expenses for multiple nomenclatures (office supplies, equipment, etc.)

### Data Relationships - Nomenclature Proofs

**Many-to-Many Relationship Example:**

```
Nomenclature 1 (Office Supplies - $5,000)  ────┐
                                               │
Nomenclature 2 (Equipment - $15,000)      ────┼──── Proof 1 (Invoice-2024-001)
                                               │
Nomenclature 3 (Software Licenses - $3,000) ──┘

Nomenclature 4 (Marketing Materials - $2,000) ──── Proof 2 (Receipt-2024-045)
```

**Database Structure:**

```sql
-- Nomenclature Proofs Table
CREATE TABLE nomenclature_proof (
  id BIGSERIAL PRIMARY KEY,
  proof_name VARCHAR(255) NOT NULL,
  description TEXT,
  file_path VARCHAR(500),
  created_at TIMESTAMP,
  updated_at TIMESTAMP
);

-- Junction Table (Many-to-Many)
CREATE TABLE proof_nomenclature (
  proof_id BIGINT REFERENCES nomenclature_proof(id),
  nomenclature_id BIGINT REFERENCES nomenclatures(id),
  linked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (proof_id, nomenclature_id)
);
```

### Redis Cache Strategy

```
Cache Keys:
- user:token:{userId}        → JWT validation cache
- budget:summary:{budgetId}  → Budget summary cache
- nomenclature:{id}          → Nomenclature details
- center:{id}                → Center details
- proof:{id}                 → Proof with linked nomenclatures

TTL Strategy:
- Tokens: Until expiration
- Budget data: 5 minutes
- Reference data: 30 minutes
- Proof data: 10 minutes
```

## Security Architecture

### Authentication Flow

```
┌────────┐                 ┌─────────┐                 ┌──────────────┐
│ Client │                 │ Gateway │                 │ User Service │
└───┬────┘                 └────┬────┘                 └──────┬───────┘
    │                           │                             │
    │ 1. POST /auth/login       │                             │
    ├──────────────────────────>│                             │
    │                           │ 2. Forward request          │
    │                           ├────────────────────────────>│
    │                           │                             │
    │                           │ 3. Validate credentials     │
    │                           │    Generate JWT             │
    │                           │<────────────────────────────┤
    │                           │                             │
    │ 4. Return tokens          │                             │
    │<──────────────────────────┤                             │
    │                           │                             │
    │ 5. Request with token     │                             │
    ├──────────────────────────>│                             │
    │                           │ 6. Validate JWT             │
    │                           │    (cached if possible)     │
    │                           │                             │
    │                           │ 7. Forward to service       │
    │                           ├──────────────────────────────────┐
    │                           │                             │    │
    │                           │<─────────────────────────────────┘
    │ 8. Return response        │                             │
    │<──────────────────────────┤                             │
```

### Authorization Model

**Role-Based Access Control (RBAC)**

```
Roles:
├── ADMIN
│   └── All permissions
├── MANAGER
│   ├── BUDGET_CREATE
│   ├── BUDGET_READ
│   ├── BUDGET_UPDATE
│   └── BUDGET_APPROVE
├── ACCOUNTANT
│   ├── BUDGET_READ
│   ├── PAYMENT_CREATE
│   └── PAYMENT_APPROVE
└── READER
    └── BUDGET_READ

Permissions checked at:
1. Gateway level (basic auth)
2. Service level (fine-grained)
```

### JWT Token Structure

```json
{
  "header": {
    "alg": "HS256",
    "typ": "JWT"
  },
  "payload": {
    "sub": "user@example.com",
    "userId": 123,
    "roles": ["MANAGER", "ACCOUNTANT"],
    "permissions": ["BUDGET_READ", "BUDGET_CREATE"],
    "iat": 1706000000,
    "exp": 1706003600
  }
}
```

## Communication Patterns

### Synchronous Communication (REST + Feign)

```
Budget Service → Center Service (via Feign)
Payment Orders → Budget Service (via Feign)
Payment Orders → Center Service (via Feign)

Example:
@FeignClient(
    name = "center-service",
    url = "${center.service.url}",
    fallback = CenterClientFallback.class
)
public interface CenterClient {
    @GetMapping("/{centerId}")
    CenterResponse getCenterById(@PathVariable Long centerId);
}
```

### Circuit Breaker Pattern

```java
@CircuitBreaker(name = "centerService", fallbackMethod = "getCenterFallback")
public CenterResponse getCenter(Long id) {
    return centerClient.getCenterById(id);
}

public CenterResponse getCenterFallback(Long id, Exception e) {
    log.warn("Center service unavailable, using cached data");
    return CenterResponse.builder()
        .id(id)
        .centerName("Unavailable")
        .build();
}
```

### Error Handling

**Standardized Error Response:**
```json
{
  "timestamp": "2024-01-29T10:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Budget year must be between 2000 and 2100",
  "path": "/api/v1/budgets"
}
```

## Deployment Architecture

### Docker Compose (Development)

```yaml
Services Start Order:
1. postgres, redis (infrastructure)
2. config-server (configuration)
3. discovery-server (service registry)
4. user-service (authentication)
5. center-service, budget-service (business services)
6. paymentorders-service (depends on budget)
7. gateway-service (last, as it routes to all)
```

### Kubernetes (Production)

```
Namespaces:
├── ebudget-infra      (postgres, redis, config)
├── ebudget-core       (discovery, gateway)
└── ebudget-services   (business services)

Deployment Strategy:
- Rolling updates
- Health checks (liveness/readiness)
- Horizontal Pod Autoscaling (HPA)
- Persistent volumes for databases

Resources:
- API Gateway: 2-4 replicas
- Business Services: 2-3 replicas
- Infrastructure: 1-2 replicas (stateful)
```

### High Availability Setup

```
                    ┌─────────────┐
                    │ Load Balancer│
                    └──────┬──────┘
                           │
        ┌──────────────────┼──────────────────┐
        ▼                  ▼                  ▼
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ Gateway (1)  │  │ Gateway (2)  │  │ Gateway (3)  │
└──────┬───────┘  └──────┬───────┘  └──────┬───────┘
       │                 │                  │
       └─────────────────┼──────────────────┘
                         │
        ┌────────────────┼────────────────┐
        ▼                ▼                ▼
   ┌─────────┐     ┌─────────┐     ┌─────────┐
   │Service-1│     │Service-2│     │Service-3│
   └─────────┘     └─────────┘     └─────────┘
        │                │                │
        └────────────────┼────────────────┘
                         │
                ┌────────┴────────┐
                ▼                 ▼
        ┌──────────────┐  ┌──────────────┐
        │PostgreSQL HA │  │  Redis       │
        │(Primary+Rep) │  │  Cluster     │
        └──────────────┘  └──────────────┘
```

## Performance Considerations

### Optimization Strategies

1. **Caching**
   - Redis for frequent queries
   - HTTP caching headers
   - Query result caching

2. **Database**
   - Connection pooling (HikariCP)
   - Indexed columns
   - Query optimization
   - Read replicas for reporting

3. **Service Communication**
   - Circuit breakers prevent cascading failures
   - Timeouts prevent hanging requests
   - Retry with exponential backoff
   - Fallback responses

4. **API Gateway**
   - Rate limiting
   - Request/response compression
   - Connection pooling

### Scalability

**Horizontal Scaling:**
- All services stateless (except databases)
- Easy to add more instances
- Load balanced automatically via Eureka

**Vertical Scaling:**
- Increase container resources
- Database optimization
- Redis cluster for cache

## Monitoring & Observability

### Health Checks

```
Service Health Endpoints:
- /actuator/health           → Overall health
- /actuator/health/liveness  → Kubernetes liveness
- /actuator/health/readiness → Kubernetes readiness
- /actuator/info            → Service info
- /actuator/metrics         → Prometheus metrics
```

### Logging Strategy

```
Log Levels by Environment:
- Development: DEBUG
- Staging: INFO
- Production: WARN/ERROR

Log Format (JSON):
{
  "timestamp": "2024-01-29T10:30:00Z",
  "level": "INFO",
  "service": "budget-service",
  "traceId": "abc123",
  "spanId": "def456",
  "message": "Budget created successfully",
  "userId": 123,
  "budgetId": 456
}
```

### Metrics to Monitor

- Request rate (requests/second)
- Error rate (errors/total requests)
- Response time (p50, p95, p99)
- Circuit breaker state
- Database connection pool
- Cache hit ratio
- Memory/CPU usage

## Best Practices & Guidelines

1. **Service Design**
   - Keep services small and focused
   - Define clear boundaries
   - Version APIs properly

2. **Data Management**
   - Each service owns its data
   - Use events for cross-service data sync
   - Implement eventual consistency

3. **Security**
   - Always validate JWT at gateway
   - Use HTTPS in production
   - Rotate secrets regularly
   - Principle of least privilege

4. **Resilience**
   - Implement circuit breakers
   - Use timeouts
   - Have fallback mechanisms
   - Test failure scenarios

5. **Observability**
   - Log all important events
   - Include correlation IDs
   - Monitor key metrics
   - Set up alerts

---

**Document Version:** 1.0
**Last Updated:** January 2026
**Author:** eBudget Development Team
