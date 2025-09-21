# System Overview

## Architecture Diagram

```mermaid
graph TB
    subgraph "Client Layer"
        WB[Web Browser]
        API[REST API Client]
        MOB[Mobile App]
    end

    subgraph "Presentation Layer"
        subgraph "Web Module"
            UI[Vaadin UI]
            REST[REST Controllers]
            PORT[Portal UI]
        end
    end

    subgraph "Business Layer"
        subgraph "Core Module"
            AS[Archive Service]
            MS[MongoDB Service]
            S3S[S3 Service]
            KS[Keycloak Service]
            WFS[Workflow Service]
            IS[Integration Service]
            DS[Data Service]
        end
    end

    subgraph "Data Layer"
        subgraph "Primary Storage"
            SQL[(SQL Server)]
        end
        subgraph "Document Storage"
            MONGO[(MongoDB)]
        end
        subgraph "File Storage"
            S3[(Amazon S3)]
        end
    end

    subgraph "External Systems"
        KC[Keycloak SSO]
        ISER[IBM i-Series]
        SMTP[Email Server]
        EXT[External APIs]
    end

    WB --> UI
    API --> REST
    MOB --> REST
    WB --> PORT

    UI --> AS
    REST --> AS
    PORT --> AS

    AS --> MS
    AS --> S3S
    AS --> KS
    AS --> WFS
    AS --> IS
    AS --> DS

    DS --> SQL
    MS --> MONGO
    S3S --> S3

    KS --> KC
    IS --> ISER
    IS --> SMTP
    IS --> EXT
```

## System Components

### 1. Client Layer

#### Web Browser Interface
- **Technology**: Modern HTML5/CSS3/JavaScript
- **Framework**: Vaadin 8.14.3
- **Features**:
  - Responsive design
  - Real-time updates via WebSocket
  - Rich UI components
  - File upload/download

#### REST API Clients
- **Protocol**: HTTP/HTTPS
- **Format**: JSON
- **Authentication**: JWT tokens
- **Documentation**: OpenAPI/Swagger

#### Mobile Support
- **Type**: Progressive Web App (PWA)
- **Compatibility**: iOS, Android
- **Offline**: Limited offline capabilities

### 2. Presentation Layer

#### Web Module (`app-web`)
Handles all user interface and API interactions:

```java
// Example Controller Structure
@RestController
@RequestMapping("/api/documents")
public class DocumentsRestController {
    @Inject
    private ArchiveService archiveService;

    @PostMapping("/archive")
    public ResponseEntity<Document> archiveDocument(
        @RequestBody DocumentRequest request) {
        // Handle document archiving
    }
}
```

**Key Components**:
- Vaadin UI screens
- REST controllers
- Security filters
- Session management

#### Portal Module (`app-portal`)
Public-facing interface for external users:
- Limited functionality
- Public document access
- Self-service features
- Simplified UI

### 3. Business Layer

#### Core Module (`app-core`)
Contains all business logic and service implementations:

**Service Architecture**:
```java
// Service Interface (in global module)
public interface ArchiveService {
    Document archiveDocument(DocumentDto dto);
    Document retrieveDocument(String id);
    List<Document> searchDocuments(SearchCriteria criteria);
}

// Service Implementation (in core module)
@Service
public class ArchiveServiceBean implements ArchiveService {
    @Inject private MongoService mongoService;
    @Inject private S3Service s3Service;

    @Override
    public Document archiveDocument(DocumentDto dto) {
        // Business logic implementation
    }
}
```

**Core Services**:

| Service | Responsibility |
|---------|---------------|
| ArchiveService | Document lifecycle management |
| MongoService | MongoDB operations |
| S3Service | File storage in S3 |
| KeycloakService | User authentication |
| WorkflowService | Process automation |
| SqlDataService | External database connections |
| RestMappingService | API data transformation |

### 4. Data Layer

#### SQL Server Database
Primary relational database for:
- System configuration
- User data
- Document metadata
- Audit logs
- Workflow definitions

**Key Tables**:
- `WFMARCHIVE_DOCUMENT_TYPE` - Document type definitions
- `WFMARCHIVE_DOCUMENT_FIELDS` - Field configurations
- `WFMARCHIVE_ORGANIZATION` - Multi-tenant data
- `WFMARCHIVE_WORKFLOWS` - Process definitions

#### MongoDB
NoSQL document store for:
- Document content
- Dynamic fields
- Full-text search
- Temporary files

**Collections**:
```javascript
// Document structure in MongoDB
{
  "_id": "DOC-2025-000001",
  "type": "INVOICE",
  "fields": {
    "invoiceNumber": "INV-000001",
    "customerName": "Acme Corp",
    "amount": 1500.00,
    "dueDate": ISODate("2025-10-30")
  },
  "metadata": {
    "created": ISODate("2025-09-21"),
    "createdBy": "john.doe",
    "version": 1
  },
  "content": BinData(...)
}
```

#### Amazon S3
Object storage for:
- Large files
- Document attachments
- Archived content
- Backup data

**Bucket Structure**:
```
wfmarchive-files/
├── documents/
│   ├── 2025/
│   │   ├── 09/
│   │   │   ├── DOC-2025-000001.pdf
│   │   │   └── DOC-2025-000002.docx
├── temp/
└── archive/
```

### 5. Integration Layer

#### Apache Camel
Message routing and transformation:
```xml
<route id="documentProcessing">
    <from uri="file:input?delete=true"/>
    <to uri="bean:documentProcessor"/>
    <to uri="mongodb:documents?operation=insert"/>
</route>
```

#### External System Connectors

**Keycloak Integration**:
- Single Sign-On (SSO)
- User provisioning
- Role synchronization
- Token validation

**IBM i-Series Integration**:
- Legacy data access
- Batch processing
- Data synchronization
- JT400 connectivity

**Email Integration**:
- Notification sending
- Document distribution
- Alert management

## Data Flow Patterns

### Document Archive Flow

```mermaid
sequenceDiagram
    participant U as User
    participant W as Web UI
    participant A as Archive Service
    participant M as MongoDB
    participant S as S3 Service
    participant Q as Audit Log

    U->>W: Upload Document
    W->>A: Archive Request
    A->>A: Validate Metadata
    A->>S: Store File
    S-->>A: File ID
    A->>M: Store Metadata
    M-->>A: Document ID
    A->>Q: Log Event
    A-->>W: Success Response
    W-->>U: Confirmation
```

### Document Retrieval Flow

```mermaid
sequenceDiagram
    participant U as User
    participant R as REST API
    participant A as Archive Service
    participant C as Cache
    participant M as MongoDB
    participant S as S3 Service

    U->>R: GET /documents/{id}
    R->>A: Retrieve Document
    A->>C: Check Cache
    alt Cache Hit
        C-->>A: Cached Data
    else Cache Miss
        A->>M: Get Metadata
        M-->>A: Document Info
        A->>S: Get File
        S-->>A: File Content
        A->>C: Update Cache
    end
    A-->>R: Document Response
    R-->>U: Document Data
```

## Security Architecture

### Authentication Flow

```mermaid
graph LR
    A[User] --> B[Login Page]
    B --> C{Auth Type}
    C -->|Local| D[CUBA Auth]
    C -->|SSO| E[Keycloak]
    D --> F[Session Token]
    E --> G[JWT Token]
    F --> H[Authorized Access]
    G --> H
```

### Authorization Model

- **Role-Based Access Control (RBAC)**
- **Document-Level Security**
- **Field-Level Permissions**
- **Organization-Based Isolation**

## Performance Considerations

### Caching Strategy

**Caffeine Cache Configuration**:
```java
@Configuration
public class CacheConfig {
    @Bean
    public Cache<String, Document> documentCache() {
        return Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(1, TimeUnit.HOURS)
            .build();
    }
}
```

### Connection Pooling

**HikariCP Configuration**:
```properties
# Connection pool settings
hikari.maximumPoolSize=50
hikari.minimumIdle=10
hikari.connectionTimeout=30000
hikari.idleTimeout=600000
hikari.maxLifetime=1800000
hikari.leakDetectionThreshold=120000
```

### Load Balancing

Support for horizontal scaling:
- Stateless services
- Session replication
- Database load balancing
- CDN for static content

## Monitoring and Observability

### Health Checks

```java
@Component
public class SystemHealthIndicator implements HealthIndicator {
    @Override
    public Health health() {
        // Check system components
        boolean dbHealthy = checkDatabase();
        boolean mongoHealthy = checkMongoDB();
        boolean s3Healthy = checkS3();

        if (dbHealthy && mongoHealthy && s3Healthy) {
            return Health.up()
                .withDetail("status", "All systems operational")
                .build();
        }
        return Health.down()
            .withDetail("status", "System degraded")
            .build();
    }
}
```

### Metrics Collection

- JMX metrics
- Application metrics
- Performance logs
- Custom dashboards

## Disaster Recovery

### Backup Strategy

- **SQL Server**: Daily full backups, hourly incremental
- **MongoDB**: Continuous replication
- **S3**: Cross-region replication
- **Configuration**: Version controlled

### High Availability

- Active-passive database clustering
- MongoDB replica sets
- S3 multi-region storage
- Application server clustering

## Next Steps

- Review [Module Structure](./modules.md) for detailed module information
- Understand [Data Flow](./data-flow.md) patterns
- Explore [Entity Model](./entity-model.md) for database design