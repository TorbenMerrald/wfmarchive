<!-- OPENSPEC:START -->
# OpenSpec Instructions

These instructions are for AI assistants working in this project.

Always open `@/openspec/AGENTS.md` when the request:
- Mentions planning or proposals (words like proposal, spec, change, plan)
- Introduces new capabilities, breaking changes, architecture shifts, or big performance/security work
- Sounds ambiguous and you need the authoritative spec before coding

Use `@/openspec/AGENTS.md` to learn:
- How to create and apply change proposals
- Spec format and conventions
- Project structure and guidelines

Keep this managed block so 'openspec update' can refresh the instructions.

<!-- OPENSPEC:END -->

# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

WFM Archive is a document management and archiving system built on the CUBA Platform (version 7.2.19) with Groovy and Java. It provides document storage, workflow management, and integration with external systems including Keycloak, MongoDB, Amazon S3, and IBM i-Series systems.

## Build System & Commands

### Essential Commands

**Build the application:**
```bash
./gradlew assemble
```

**Build WAR file for deployment:**
```bash
./gradlew buildWar
```

**Build uber JAR for standalone deployment:**
```bash
./gradlew buildUberJar
```

**Database operations:**
```bash
# Create local development database
./gradlew createDb

# Update local development database
./gradlew updateDb

# Update Bitbucket/Docker database
./gradlew updateBitbucketDatabase

# Create Bitbucket/Docker database
./gradlew createBitbucketDatabase
```

**Development server:**
```bash
# Deploy and restart local Tomcat
./gradlew restart

# Deploy individual modules
./gradlew :app-core:deploy
./gradlew :app-web:deploy
./gradlew :app-portal:deploy
```

**Testing:**
```bash
# Run all tests
./gradlew test

# Run tests for specific module
./gradlew :app-core:test
```

**Themes and UI:**
```bash
# Build SCSS themes
./gradlew buildScssThemes

# Deploy themes
./gradlew deployThemes
```

### Docker Development

**Build Docker image:**
```bash
docker build -t wfmarchive .
```

**Run with Docker Compose:**
```bash
cd docker-image
docker-compose up
```

**Alternative Docker Compose (Compose V2):**
```bash
cd docker-image
docker compose up
```

## Architecture Overview

### Module Structure

The application follows CUBA Platform's standard multi-tier architecture:

- **app-global**: Shared entities, services, and configurations
- **app-core**: Middle tier with business logic, service implementations, and database access
- **app-web**: Web tier with UI screens, controllers, and web-specific configurations
- **app-portal**: External portal for public access

### Key Entities

**Document Management:**
- `DocumentType`: Defines document categories and their field structures
- `DocumentFields`: Individual field definitions with validation and lookup capabilities
- `Foldertype`: Hierarchical folder structure definitions
- `ArchivingEvents`: Document archiving workflow configurations

**Data Integration:**
- `Mapping`: XML to document field mappings
- `RestMapping`: REST API to document field mappings  
- `Database`: External database connection configurations
- `Organization`: Multi-tenant organization structure

**User Management:**
- `ExtUser`: Extended user entity with database and role associations
- Various role entities for access control

### Service Layer Architecture

Services are defined as interfaces in `app-global/service/` and implemented as beans in `app-core/service/` with the `Bean` suffix:

- `ArchiveService`: Core document archiving functionality
- `MongoService`: MongoDB document storage operations
- `AmazonS3Service`: AWS S3 file storage operations
- `KeycloakService`: User authentication and management
- `ISeriesIntegrationService`: IBM i-Series system integration
- `WorkflowStatusService`: Business process workflow management
- `SqlDataService`: External SQL database connections with HikariCP pooling
- `DocumentTypeService`: Document type configuration and validation
- `RestMappingService`: REST API data transformation and mapping

### Data Storage

- **Primary Database**: Microsoft SQL Server for metadata and configuration
- **Document Storage**: MongoDB for document content and fields
- **File Storage**: Amazon S3 for binary file storage
- **Cache**: Caffeine for performance optimization

## Technology Stack

- **Framework**: CUBA Platform 7.2.19
- **Languages**: Java 11, Groovy 2.5.14
- **Frontend**: Vaadin 8.14.3 with custom themes
- **Build Tool**: Gradle 5.6.4
- **Database**: Microsoft SQL Server with HSQLDB for development
- **Document Store**: MongoDB 4.10+
- **Message Queue**: Apache Camel 2.25.0
- **Workflow Engine**: Flowable 6.5.0
- **Authentication**: Keycloak integration
- **Testing**: JUnit 5 with Jupiter

## Development Guidelines

### Code Organization

- **Entities**: Located in `modules/global/src/dk/bpas/wfmarchive/entity/`
- **Services**: Interfaces in `global/service/`, implementations in `core/service/`
- **UI Screens**: Located in `modules/web/src/dk/bpas/wfmarchive/web/screens/`
- **REST Controllers**: Located in `modules/web/src/dk/bpas/wfmarchive/web/controllers/rest/`

### Configuration Files

- **Database Config**: `modules/core/src/dk/bpas/wfmarchive/app.properties`
- **Development Config**: `modules/core/src/dk/bpas/wfmarchive/dev-app.properties`
- **Docker Config**: `modules/core/src/dk/bpas/wfmarchive/docker-app.properties`
- **Web Config**: `modules/web/src/dk/bpas/wfmarchive/web-app.properties`

### Database Configuration

Database credentials should be configured via environment variables. See `.env.example` for required variables:
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` - Production/Docker database
- `DEV_DB_HOST`, `DEV_DB_NAME`, `DEV_DB_USER`, `DEV_DB_PASSWORD` - Development database

### Internationalization

The application supports Danish and English localization:
- Message files are located alongside screens as `messages.properties` and `messages_da.properties`
- Global messages in `modules/global/src/dk/bpas/wfmarchive/messages.properties`

### Workflow Integration

Business processes are defined in `modules/core/src/dk/bpas/wfmarchive/flowable/` using Flowable BPMN engine. Key workflows include:
- Document processing workflows
- Invoice processing integration with A4 system
- Barcode generation for EDI invoices

### External Integrations

- **Keycloak**: User authentication and management
- **MongoDB**: Document and field storage
- **Amazon S3**: File storage and migration
- **IBM i-Series**: Legacy system integration via JT400
- **Apache Camel**: Message routing and transformation
- **A4 System**: Invoice processing and EDI integration
- **HikariCP**: High-performance JDBC connection pooling

## Testing

Tests are located in `modules/core/test/` and use JUnit 5. Key test configuration:
- Test container setup in `WfmarchiveTestContainer.java`
- Keycloak integration tests in `core/KeycloakIntegrationTest.java`

## Deployment

### CI/CD Pipeline

The project uses Bitbucket Pipelines for automated build and deployment:
- Builds WAR files for deployment (`gradle buildWar`)
- Creates and updates test databases (`gradle updateBitbucketDatabase`, `gradle createBitbucketDatabase`)
- Builds Docker images and pushes to Docker Hub (manual deployment step)
- Generates Install4J installers for Windows deployment (manual deployment step)
- Pipeline configuration in `bitbucket-pipelines.yml` with SQL Server and MongoDB services

### Environment Profiles

- **Development**: Uses HSQLDB and local configurations
- **Docker**: Configured for containerized deployment (see `docker-image/compose.yaml`)
- **Production**: Uses SQL Server with external service configurations

## Error Handling & Debugging

### Database Connection Issues

The application uses HikariCP connection pooling for external database connections. When database servers cannot be contacted:
- Connection pool initialization may fail in `SqlDataServiceBean`
- Check configuration in respective `app.properties` files
- Monitor connection pool status and retry logic
- Verify network connectivity to database hosts

### Logging Configuration

- Development: `deploy/app_home/logback.xml`
- Production: `etc/logback.xml` and `etc/uber-jar-logback.xml`
- Application logs: `deploy/app_home/logs/app.log`
- Performance logs: `deploy/app_home/logs/perfstat.log`