# Project Context

## Purpose
WFM Archive is a document management and archiving system that provides document storage, workflow management, and integration with external systems. It enables organizations to archive, index, search, and retrieve documents while supporting complex business workflows and multi-tenant configurations.

Key goals:
- Secure document storage and retrieval
- Flexible document type and field configuration
- Multi-tenant organization support
- Integration with legacy systems (IBM i-Series) and modern services (S3, MongoDB)
- Business process automation via workflows

## Tech Stack
- **Framework**: CUBA Platform 7.2.19 (Vaadin 8.14.3 frontend)
- **Languages**: Java 11, Groovy 2.5.14
- **Build Tool**: Gradle 5.6.4
- **Primary Database**: PostgreSQL (migrations), Microsoft SQL Server (production metadata)
- **Document Storage**: MongoDB 4.10+
- **File Storage**: Amazon S3
- **Message Queue**: Apache Camel 2.25.0
- **Workflow Engine**: Flowable 6.5.0
- **Authentication**: Keycloak SSO integration
- **Connection Pooling**: HikariCP
- **Caching**: Caffeine
- **Testing**: JUnit 5 with Jupiter
- **Legacy Integration**: JT400 for IBM i-Series

## Project Conventions

### Code Style
- **Service Pattern**: Interfaces defined in `app-global/service/`, implementations in `app-core/service/` with `Bean` suffix (e.g., `ArchiveService` interface, `ArchiveServiceBean` implementation)
- **Entity Location**: All entities in `modules/global/src/dk/bpas/wfmarchive/entity/`
- **UI Screens**: Located in `modules/web/src/dk/bpas/wfmarchive/web/screens/`
- **REST Controllers**: Located in `modules/web/src/dk/bpas/wfmarchive/web/controllers/rest/`
- **Naming**: Use camelCase for variables and methods; PascalCase for classes
- **Localization**: Dual language support (Danish primary, English). Message files alongside screens as `messages.properties` and `messages_da.properties`

### Architecture Patterns
- **Multi-tier CUBA Architecture**:
  - `app-global`: Shared entities, service interfaces, and configurations
  - `app-core`: Middle tier with business logic, service implementations, database access
  - `app-web`: Web tier with UI screens, controllers, web-specific configurations
  - `app-portal`: External portal for public access
- **Service Layer**: Business logic encapsulated in service beans with clear interfaces
- **Repository Pattern**: Database access through CUBA's DataManager and custom services
- **External Storage Strategy**: Metadata in SQL Server, documents in MongoDB, files in S3

### Testing Strategy
- Tests located in `modules/core/test/`
- JUnit 5 with Jupiter framework
- Test container setup via `WfmarchiveTestContainer.java`
- Integration tests for external services (Keycloak, MongoDB)
- Run tests with `./gradlew test` or `./gradlew :app-core:test`

### Git Workflow
- **Main branch**: `master` (production-ready code)
- **Development branch**: `develop` (integration branch)
- **Feature branches**: Created from `develop` for new features
- **Commit messages**: Imperative mood, descriptive of change (e.g., "Fix migration resume logic", "Add diagnostic logging")
- **PR target**: Pull requests typically target `master` for releases

## Domain Context
- **Document Types**: Configurable templates defining document structure and fields
- **Folder Types**: Hierarchical folder structures for organizing documents
- **Mappings**: XML-to-document and REST-to-document field transformations
- **Organizations**: Multi-tenant isolation of data and configurations
- **Archiving Events**: Workflow triggers for document lifecycle management
- **Migrations**: Data movement between systems (e.g., legacy to MongoDB)
- **Databases**: External database connections for SQL lookups and integrations

## Important Constraints
- **CUBA Platform 7.2.19**: Must follow CUBA conventions and use CUBA's DataManager for data access
- **Gradle 5.6.4**: Build scripts must be compatible with this version
- **Java 11**: Target runtime; avoid Java 17+ features
- **SQL Server Compatibility**: All database queries must work with SQL Server syntax
- **PostgreSQL for migrations**: DB update scripts use PostgreSQL dialect in `modules/core/db/`
- **Backward Compatibility**: Changes should not break existing document types or workflows
- **Multi-tenant Data Isolation**: All queries must respect organization boundaries

## External Dependencies

### Authentication & Authorization
- **Keycloak**: SSO authentication, user management, role synchronization
- Service: `KeycloakService` / `KeycloakServiceBean`

### Document & File Storage
- **MongoDB**: Document content and indexed fields
- Service: `MongoService` / `MongoServiceBean`
- **Amazon S3**: Binary file storage and migration
- Service: `AmazonS3Service` / `AmazonS3ServiceBean`

### Legacy Systems
- **IBM i-Series**: Integration via JT400 library
- Service: `ISeriesIntegrationService`

### Business Processes
- **Flowable**: BPMN workflow engine
- Processes in `modules/core/src/dk/bpas/wfmarchive/flowable/`
- **A4 System**: Invoice processing and EDI integration
- **Apache Camel**: Message routing and transformation

### Connection Management
- **HikariCP**: High-performance JDBC connection pooling for external databases
- Managed by `SqlDataService` / `SqlDataServiceBean`