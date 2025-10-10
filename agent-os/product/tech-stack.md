# Tech Stack

## Framework & Runtime

### Application Framework
- **CUBA Platform 7.2.19** — Enterprise Java application framework providing multi-tier architecture, UI components, and business logic scaffolding
- **Spring Framework** — Core dependency injection and enterprise features (embedded in CUBA)
- **Vaadin 8.14.3** — Server-side UI framework for rich web applications

### Language/Runtime
- **Java 11 (OpenJDK)** — Primary application language with LTS support
- **Groovy 2.5.14** — Dynamic scripting for business rules and configurations
- **JVM Runtime** — Cross-platform execution environment

### Build & Package Management
- **Gradle 5.6.4** — Build automation and dependency management
- **Maven Central** — Primary artifact repository
- **NPM** — Frontend asset management for themes

## Frontend

### UI Framework
- **Vaadin 8.14.3** — Component-based server-side UI framework
- **GWT (Google Web Toolkit)** — Client-side compilation (via Vaadin)
- **HTML5/CSS3** — Modern web standards

### Styling & Themes
- **SCSS** — CSS preprocessor for theme development
- **Halo Theme** — CUBA Platform base theme
- **Custom Themes** — Organization-specific branding support

### Client-Side Libraries
- **JavaScript** — Client-side scripting for custom components
- **Vaadin JavaScript API** — Client-server communication
- **PDF.js** — Document preview capabilities

## Database & Storage

### Primary Database
- **Microsoft SQL Server 2017+** — Production relational database for metadata and configuration
- **HSQLDB 2.4.1** — In-memory database for development and testing
- **JDBC** — Database connectivity standard

### Document Storage
- **MongoDB 4.10+** — NoSQL document store for content and dynamic fields
- **GridFS** — Large file storage in MongoDB
- **MongoDB Java Driver 4.3.4** — Native MongoDB connectivity

### File Storage
- **Amazon S3** — Cloud object storage for binary files
- **AWS SDK for Java 1.12.x** — S3 integration library
- **Local Filesystem** — Development and backup storage option

### Connection Pooling
- **HikariCP 3.4.5** — High-performance JDBC connection pooling
- **Built-in CUBA pooling** — Default connection management

### Caching
- **Caffeine Cache** — High-performance in-memory caching
- **JPA Second Level Cache** — Entity caching via EclipseLink
- **Query Cache** — Database query result caching

## Business Process & Integration

### Workflow Engine
- **Flowable 6.5.0** — BPMN 2.0 workflow engine
- **BPMN Modeler** — Visual workflow design tools

### Message Queue & Integration
- **Apache Camel 2.25.0** — Enterprise integration patterns
- **JMS** — Java Message Service for async processing
- **REST/SOAP** — Web service integration

### Authentication & Security
- **Keycloak** — Identity and access management
- **OAuth 2.0/OIDC** — Modern authentication protocols
- **Spring Security** — Application-level security (via CUBA)
- **LDAP/Active Directory** — Enterprise directory integration

## External System Integration

### Legacy Systems
- **IBM i-Series/AS400** — JT400 library for native integration
- **JT400 10.7** — IBM Toolbox for Java
- **DB2 for i** — IBM i database connectivity

### Invoice & EDI
- **A4 System Integration** — Danish invoice processing system
- **EDI X12/EDIFACT** — Electronic data interchange
- **Barcode4j 2.1** — Barcode generation library
- **ZXing** — Barcode scanning and reading

### External Databases
- **JDBC Drivers** — Multi-database support (Oracle, MySQL, PostgreSQL)
- **Dynamic DataSource** — Runtime database connection switching
- **SQL Query Builder** — Dynamic query generation

## Testing & Quality

### Test Frameworks
- **JUnit 5 (Jupiter)** — Unit and integration testing
- **Mockito 3.x** — Mock object framework
- **TestContainers** — Integration testing with Docker

### Code Quality
- **SonarQube** — Code quality analysis
- **SpotBugs** — Static analysis for bugs
- **Checkstyle** — Code style enforcement

### Performance Testing
- **JMeter** — Load and performance testing
- **JProfiler** — JVM profiling
- **Micrometer** — Application metrics

## Deployment & Infrastructure

### Application Servers
- **Apache Tomcat 9.x** — Servlet container for WAR deployment
- **Embedded Tomcat** — Uber JAR deployment option
- **Jetty** — Alternative servlet container

### Containerization
- **Docker** — Container platform
- **Docker Compose** — Multi-container orchestration
- **Alpine Linux** — Base image for containers

### CI/CD Pipeline
- **Bitbucket Pipelines** — Automated build and deployment
- **Gradle Build** — Build automation scripts
- **Atlassian Bamboo** — Alternative CI/CD platform

### Application Packaging
- **WAR Files** — Traditional Java web application archives
- **Uber JAR** — Standalone executable JAR with embedded server
- **Install4J** — Windows installer creation
- **Docker Images** — Container-based deployment

### Monitoring & Logging
- **Logback** — Logging framework
- **SLF4J** — Logging facade
- **Log4j2** — Alternative logging implementation
- **Application Insights** — Azure monitoring (optional)

## Development Tools

### IDE & Development
- **IntelliJ IDEA Ultimate** — Primary development IDE
- **CUBA Studio Plugin** — CUBA Platform tooling
- **Eclipse** — Alternative IDE support
- **Visual Studio Code** — Lightweight editing

### Version Control
- **Git** — Source code version control
- **Bitbucket** — Git repository hosting
- **Git Flow** — Branching strategy

### Database Tools
- **SQL Server Management Studio** — SQL Server administration
- **MongoDB Compass** — MongoDB GUI
- **Liquibase** — Database migration management (via CUBA)

### API Development
- **Postman** — API testing and documentation
- **Swagger/OpenAPI** — REST API documentation
- **SoapUI** — SOAP/REST testing

## Internationalization

### Localization Framework
- **Java ResourceBundles** — Message localization
- **CUBA Messages** — Platform localization support
- **Supported Languages** — Danish (da), English (en)

## Third-Party Services

### Cloud Services
- **Amazon Web Services (AWS)** — S3 storage, optional compute
- **Microsoft Azure** — Alternative cloud platform
- **Docker Hub** — Container registry

### External APIs
- **CVR API** — Danish company registry
- **NemID/MitID** — Danish digital identity (planned)
- **e-Boks** — Digital mail integration (planned)

## Libraries & Dependencies

### Utility Libraries
- **Apache Commons** — Common utilities
- **Google Guava** — Core Java extensions
- **Jackson** — JSON processing
- **JAXB** — XML binding

### Report Generation
- **YARG** — CUBA reporting engine
- **JasperReports** — Alternative reporting
- **Apache POI** — Excel generation

### Scheduling
- **Quartz Scheduler** — Job scheduling (via CUBA)
- **Spring Scheduler** — Lightweight scheduling

## Security & Compliance

### Encryption
- **TLS 1.2/1.3** — Transport layer security
- **AES-256** — Data encryption at rest
- **bcrypt** — Password hashing

### Compliance Tools
- **GDPR Compliance** — Data privacy features
- **Audit Logging** — Comprehensive audit trails
- **Data Retention** — Configurable retention policies