# WFM Archive Documentation

Welcome to the WFM Archive documentation. This comprehensive guide covers everything from getting started to advanced deployment scenarios.

## Overview

WFM Archive is a robust document management and archiving system built on the CUBA Platform. It provides enterprise-grade document storage, workflow management, and seamless integration with external systems including Keycloak, MongoDB, Amazon S3, and IBM i-Series.

## Quick Navigation

### 🚀 [Getting Started](./getting-started/)
- [Prerequisites](./getting-started/prerequisites.md) - System requirements and dependencies
- [Installation](./getting-started/installation.md) - Step-by-step installation guide
- [Configuration](./getting-started/configuration.md) - Environment configuration
- [Quick Start](./getting-started/quick-start.md) - Get up and running quickly

### 🏗️ [Architecture](./architecture/)
- [System Overview](./architecture/system-overview.md) - High-level architecture
- [Modules](./architecture/modules.md) - CUBA Platform module structure
- [Data Flow](./architecture/data-flow.md) - How data moves through the system
- [Entity Model](./architecture/entity-model.md) - Database schema and relationships
- [Integrations](./architecture/integrations.md) - External system connections

### 🔌 [API Documentation](./api/)
- [REST Endpoints](./api/rest-endpoints.md) - Complete API reference
- [Authentication](./api/authentication.md) - Keycloak authentication setup
- [Examples](./api/examples.md) - Practical API usage examples
- [Error Codes](./api/error-codes.md) - Error handling guide

### ⚙️ [Services](./services/)
- [Archive Service](./services/archive-service.md) - Document archiving operations
- [MongoDB Service](./services/mongo-service.md) - Document storage
- [S3 Service](./services/s3-service.md) - File storage integration
- [Keycloak Service](./services/keycloak-service.md) - User management
- [Workflow Service](./services/workflow-service.md) - Business process automation
- [Integration Services](./services/integration-services.md) - External systems

### 👨‍💻 [Development](./development/)
- [Setup](./development/setup.md) - Development environment setup
- [Project Structure](./development/project-structure.md) - Code organization
- [Coding Standards](./development/coding-standards.md) - Best practices
- [Testing](./development/testing.md) - Test strategy and execution
- [Debugging](./development/debugging.md) - Troubleshooting tips
- [Contributing](./development/contributing.md) - How to contribute

### 🚢 [Deployment](./deployment/)
- [Build Process](./deployment/build-process.md) - Gradle build commands
- [Docker](./deployment/docker.md) - Container deployment
- [Production](./deployment/production.md) - Production deployment guide
- [CI/CD](./deployment/ci-cd.md) - Automated deployment pipelines
- [Troubleshooting](./deployment/troubleshooting.md) - Common issues

### 📊 [Operations](./operations/)
- [Monitoring](./operations/monitoring.md) - System monitoring and logging
- [Backup & Restore](./operations/backup-restore.md) - Data protection
- [Performance](./operations/performance.md) - Performance optimization
- [Maintenance](./operations/maintenance.md) - Routine maintenance tasks

### 📚 [Reference](./reference/)
- [Configuration Reference](./reference/configuration-reference.md) - All configuration options
- [Database Schema](./reference/database-schema.md) - Complete schema documentation
- [Gradle Tasks](./reference/gradle-tasks.md) - Available build tasks
- [Glossary](./reference/glossary.md) - Terms and definitions

## Technology Stack

| Component | Technology | Version |
|-----------|------------|---------|
| Framework | CUBA Platform | 7.2.19 |
| Language | Java / Groovy | 11 / 2.5.14 |
| Frontend | Vaadin | 8.14.3 |
| Build Tool | Gradle | 5.6.4 |
| Primary Database | Microsoft SQL Server | - |
| Document Store | MongoDB | 4.10+ |
| File Storage | Amazon S3 | - |
| Workflow Engine | Flowable | 6.5.0 |
| Authentication | Keycloak | - |
| Message Queue | Apache Camel | 2.25.0 |

## Key Features

- **Document Management**: Comprehensive document archiving with metadata and versioning
- **Workflow Automation**: Business process automation using Flowable BPMN
- **Multi-tenant Support**: Organization-based data isolation
- **External Integrations**: Seamless integration with enterprise systems
- **Advanced Search**: Full-text search across documents and metadata
- **Role-Based Access**: Fine-grained permission control
- **REST API**: Complete RESTful API for external system integration
- **Audit Trail**: Comprehensive logging and audit capabilities

## Getting Help

- **Issues**: Report bugs or request features on [GitHub Issues](https://github.com/your-org/wfmarchive/issues)
- **Contact**: Reach out to the development team
- **Support**: Check the [Troubleshooting Guide](./deployment/troubleshooting.md)

## License

[Your License Information]

---

*Last updated: September 2025*