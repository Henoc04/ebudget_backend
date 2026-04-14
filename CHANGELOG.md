# Changelog

All notable changes to the eBudget microservices project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-01-29

### Added

#### Infrastructure
- Spring Cloud Gateway for API routing and authentication
- Eureka Service Discovery for service registry
- Spring Cloud Config Server for centralized configuration
- Docker Compose setup for local development
- Kubernetes manifests for production deployment
- PostgreSQL 17 with multi-database setup
- Redis 7 for caching and session management
- PgAdmin for database management (dev profile)

#### Security
- JWT-based authentication system
- Role-Based Access Control (RBAC)
- Common Security Module for shared security components
- Permission-based authorization
- CORS configuration at Gateway level
- Secure inter-service communication with Feign clients
- Password encryption with BCrypt

#### User Service (8040)
- User registration and authentication
- Login with JWT token generation
- Refresh token mechanism
- User management CRUD operations
- Role and permission management
- User profile management
- Password reset functionality

#### Center Service (8050)
- Cost center management
- Center CRUD operations
- Department structure support
- Center-budget associations
- Feign client for inter-service communication

#### Budget Service (8060)
- Complete budget lifecycle management
- Budget CRUD operations
- Budget status workflow (DRAFT, SUBMITTED, APPROVED, REJECTED)
- Activity and sub-activity management
- Nomenclature (line items) management
- Nomenclature categories
- **Budget History & Versioning**:
  - Complete audit trail of all budget modifications
  - Version comparison
  - Restore previous versions
  - Paginated history view
- **Nomenclature Proofs**:
  - Document management for nomenclature justifications
  - Proof upload and retrieval
  - **Many-to-many relationship**: Link a single proof to multiple nomenclatures
  - Reusable proofs across different budget line items
- Budget funding sources management
- Recipe (revenue) management
- Redis caching for improved performance
- Feign client to Center Service

#### Payment Orders Service (8070)
- Supplier registry management
- Supplier CRUD operations
- Payment order creation and tracking
- Order status management
- Supporting document management
- Integration with Budget Service for nomenclature validation
- Integration with Center Service for center validation
- Role-based access control for suppliers and orders

#### Monitoring & Observability
- Spring Boot Actuator health checks
- Eureka Dashboard for service monitoring
- Resilience4j circuit breakers
- Structured logging with correlation IDs
- Health check endpoints for Kubernetes
- Optional ELK Stack integration
- Optional Zipkin distributed tracing

#### Testing
- Unit tests for service layer
- Integration tests with Testcontainers
- Controller tests with MockMvc
- Repository tests
- Test scripts for authentication and CORS

#### Documentation
- Comprehensive README with quick start guide
- Architecture documentation (ARCHITECTURE.md)
- CORS configuration guide
- Authentication harmonization guide
- API examples and usage
- Troubleshooting guide
- Contributing guidelines
- Environment variable documentation

#### DevOps
- Multi-stage Docker builds
- Health check configurations
- Service dependency management
- Environment-based profiles (dev, prod)
- Database initialization scripts
- Test scripts (PowerShell and Bash)

### Security Features
- JWT access tokens (15 minutes default)
- JWT refresh tokens (7 days default)
- Token validation at Gateway
- Role-based permissions
- Secure password storage
- CORS protection
- Rate limiting capability

### Performance Optimizations
- Redis caching layer
- Database connection pooling (HikariCP)
- Lazy loading and fetch strategies
- Paginated API responses
- Database indexes
- Query optimization

### API Endpoints

**User Service:**
- `POST /api/v1/auth/login` - User login
- `POST /api/v1/auth/register` - User registration
- `POST /api/v1/auth/refresh` - Token refresh
- `GET /api/v1/users` - List users
- `POST /api/v1/roles` - Create role

**Center Service:**
- `GET /api/v1/centers` - List centers
- `POST /api/v1/centers` - Create center
- `GET /api/v1/centers/{id}` - Get center
- `PUT /api/v1/centers` - Update center
- `DELETE /api/v1/centers/{id}` - Delete center

**Budget Service:**
- Budget Management:
  - `GET /api/v1/budgets` - List budgets
  - `POST /api/v1/budgets` - Create budget
  - `GET /api/v1/budgets/{id}` - Get budget
  - `PUT /api/v1/budgets` - Update budget
  - `DELETE /api/v1/budgets/{id}` - Delete budget
  - `PUT /api/v1/budgets/status` - Change status
- Budget History:
  - `GET /api/v1/budgets/{id}/history` - Get history
  - `GET /api/v1/budgets/{id}/history/paginated` - Paginated history
  - `GET /api/v1/budgets/{id}/history/version/{version}` - Get version
  - `GET /api/v1/budgets/{id}/history/compare` - Compare versions
  - `POST /api/v1/budgets/{id}/history/restore/{version}` - Restore version
- Nomenclature Proofs:
  - `GET /api/v1/proofs` - List proofs
  - `POST /api/v1/proofs` - Create proof
  - `GET /api/v1/proofs/{id}` - Get proof
  - `GET /api/v1/proofs/by-nomenclature/{id}` - Get by nomenclature
- Activities, Sub-Activities, Nomenclatures, Categories, Funding, Recipes

**Payment Orders Service:**
- `GET /api/v1/suppliers` - List suppliers
- `POST /api/v1/suppliers` - Create supplier
- `GET /api/v1/suppliers/{id}` - Get supplier
- `GET /api/v1/payment-orders` - List orders
- `POST /api/v1/payment-orders` - Create order

### Changed
- N/A (Initial release)

### Deprecated
- N/A (Initial release)

### Removed
- Old user service implementation (replaced with new user-service)

### Fixed
- N/A (Initial release)

### Security
- All API endpoints secured with JWT
- Secrets externalized via environment variables
- No credentials in version control
- HTTPS support ready for production

---

## [Unreleased]

### Planned for Next Release

#### Features
- [ ] Email notifications for budget approvals
- [ ] Budget template system
- [ ] Advanced reporting dashboard
- [ ] Budget forecasting
- [ ] Multi-currency support
- [ ] Document upload to cloud storage (S3/Azure)
- [ ] Webhook integrations
- [ ] Mobile API optimizations

#### Infrastructure
- [ ] Prometheus & Grafana integration
- [ ] Enhanced distributed tracing
- [ ] Automated backup system
- [ ] Multi-region deployment support

#### Improvements
- [ ] Enhanced circuit breaker configuration
- [ ] Performance optimization for large datasets
- [ ] Extended test coverage (target: 90%)
- [ ] API rate limiting enhancements

---

## Version History Summary

| Version | Release Date | Description |
|---------|--------------|-------------|
| 1.0.0   | 2026-01-29   | Initial release with complete microservices architecture |

---

## Notes

### Breaking Changes
- N/A for initial release

### Migration Guide
- N/A for initial release

### Known Issues
- Zipkin connection warnings in logs (non-blocking)
- PgAdmin requires `--profile dev` to start

### Upgrade Path
- N/A for initial release

---

**Maintained by:** eBudget Development Team
**Last Updated:** January 29, 2026
