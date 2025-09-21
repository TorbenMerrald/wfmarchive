# Module Structure

WFM Archive follows CUBA Platform's standard multi-module architecture, providing clear separation of concerns and enabling independent development and deployment of different application layers.

## Module Overview

```mermaid
graph TD
    subgraph "Application Modules"
        G[app-global<br/>Shared Definitions]
        C[app-core<br/>Business Logic]
        W[app-web<br/>Web Interface]
        P[app-portal<br/>Public Portal]
    end

    W --> G
    C --> G
    P --> G
    W --> C
    P --> C

    style G fill:#e1f5fe
    style C fill:#fff9c4
    style W fill:#f3e5f5
    style P fill:#e8f5e9
```

## Module Details

### 1. Global Module (`app-global`)

**Location**: `modules/global/`

**Purpose**: Shared components used across all tiers

**Contents**:
```
modules/global/src/dk/bpas/wfmarchive/
├── entity/              # JPA entities
│   ├── DocumentType.java
│   ├── DocumentFields.java
│   ├── Organization.java
│   └── ... (37+ entities)
├── service/             # Service interfaces
│   ├── ArchiveService.java
│   ├── MongoService.java
│   ├── KeycloakService.java
│   └── ... (40+ services)
├── dto/                 # Data Transfer Objects
├── views/               # CUBA View definitions
└── messages.properties  # i18n resources
```

**Key Components**:

#### Entity Definitions
```java
@Table(name = "WFMARCHIVE_DOCUMENT_TYPE")
@Entity(name = "wfmarchive_DocumentType")
public class DocumentType extends StandardEntity {
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @NotNull
    @Column(name = "CODE", nullable = false, unique = true)
    private String code;

    @OneToMany(mappedBy = "documentType")
    private List<DocumentFields> fields;

    // Additional fields and methods
}
```

#### Service Interfaces
```java
public interface ArchiveService {
    String NAME = "wfmarchive_ArchiveService";

    Document archiveDocument(DocumentDto document);

    Document retrieveDocument(String documentId);

    SearchResult searchDocuments(SearchCriteria criteria);

    void deleteDocument(String documentId);
}
```

**Dependencies**:
- CUBA Platform global
- JPA annotations
- Validation framework
- Apache Commons

### 2. Core Module (`app-core`)

**Location**: `modules/core/`

**Purpose**: Middle tier containing business logic and data access

**Structure**:
```
modules/core/src/dk/bpas/wfmarchive/
├── service/                    # Service implementations
│   ├── ArchiveServiceBean.java
│   ├── MongoServiceBean.java
│   └── ... (40+ beans)
├── listener/                   # Entity listeners
│   ├── DocumentTypeListener.java
│   └── AuditListener.java
├── jmx/                       # JMX beans
├── flowable/                  # Workflow definitions
├── security/                  # Security configurations
└── app.properties            # Core configuration
```

**Service Implementation Pattern**:
```java
@Service(ArchiveService.NAME)
public class ArchiveServiceBean implements ArchiveService {

    @Inject private DataManager dataManager;
    @Inject private MongoService mongoService;
    @Inject private AmazonS3Service s3Service;
    @Inject private Metadata metadata;

    @Override
    @Transactional
    public Document archiveDocument(DocumentDto dto) {
        // Validate input
        validateDocument(dto);

        // Store file in S3
        String fileId = s3Service.uploadFile(dto.getFile());

        // Store metadata in MongoDB
        String docId = mongoService.storeDocument(dto.getMetadata());

        // Create audit log
        createAuditLog(docId, "ARCHIVED");

        // Return document
        return buildDocument(docId, fileId);
    }
}
```

**Key Features**:
- Transaction management
- Security enforcement
- Business rule validation
- Integration orchestration
- Background task processing

**Configuration Files**:
- `app.properties` - Production settings
- `dev-app.properties` - Development settings
- `docker-app.properties` - Docker settings
- `spring.xml` - Spring context
- `persistence.xml` - JPA configuration

### 3. Web Module (`app-web`)

**Location**: `modules/web/`

**Purpose**: Web user interface and REST API

**Structure**:
```
modules/web/src/dk/bpas/wfmarchive/web/
├── screens/                   # Vaadin UI screens
│   ├── document/
│   │   ├── DocumentBrowse.java
│   │   ├── DocumentEdit.java
│   │   └── document-browse.xml
│   ├── documenttype/
│   └── ... (50+ screens)
├── controllers/               # REST controllers
│   └── rest/
│       └── DocumentsRestController.java
├── security/                  # Security filters
├── theme/                     # UI themes
└── web-app.properties        # Web configuration
```

**Screen Definition Example**:
```java
@UiController("wfmarchive_Document.browse")
@UiDescriptor("document-browse.xml")
@LookupComponent("documentsTable")
public class DocumentBrowse extends StandardLookup<Document> {

    @Inject private GroupTable<Document> documentsTable;
    @Inject private ArchiveService archiveService;

    @Subscribe
    public void onInit(InitEvent event) {
        // Initialize screen
    }

    @Subscribe("archiveBtn")
    public void onArchiveBtnClick(Button.ClickEvent event) {
        // Handle archive action
    }
}
```

**REST Controller Example**:
```java
@RestController("restapi_DocumentsController")
@RequestMapping("/api/documents")
@Api(description = "Document management API")
public class DocumentsRestController {

    @Inject private ArchiveService archiveService;

    @PostMapping("/archive")
    @ApiOperation("Archive a new document")
    public ResponseEntity<DocumentResponse> archiveDocument(
            @RequestBody DocumentRequest request) {
        Document doc = archiveService.archiveDocument(request.toDto());
        return ResponseEntity.ok(new DocumentResponse(doc));
    }
}
```

**UI Components**:
- Vaadin 8.14.3 components
- Custom widgets
- Theme variations
- Responsive layouts

### 4. Portal Module (`app-portal`)

**Location**: `modules/portal/`

**Purpose**: Public-facing portal for external users

**Structure**:
```
modules/portal/src/dk/bpas/wfmarchive/portal/
├── controller/               # Portal controllers
├── security/                 # Portal security
├── config/                   # Portal configuration
└── portal-app.properties    # Portal settings
```

**Key Differences from Web Module**:
- Simplified UI
- Limited functionality
- Public access support
- Anonymous user support
- Separate security context

## Module Dependencies

```mermaid
graph LR
    subgraph "Build Dependencies"
        WEB[app-web] --> GLOBAL[app-global]
        WEB --> CORE[app-core]
        PORTAL[app-portal] --> GLOBAL
        PORTAL --> CORE
        CORE --> GLOBAL
    end

    subgraph "Runtime Dependencies"
        CORE --> DB[(Database)]
        CORE --> MONGO[(MongoDB)]
        CORE --> S3[(S3)]
        WEB --> CLIENT[Client Browser]
        PORTAL --> PUBLIC[Public Users]
    end
```

## Module Communication

### Service Invocation
```java
// From Web module calling Core service
@Inject
private ArchiveService archiveService;

public void processDocument() {
    // Service proxy handles remote invocation
    Document doc = archiveService.archiveDocument(dto);
}
```

### Event System
```java
// Publishing event in Core
@Component
public class DocumentEventPublisher {
    @Inject private Events events;

    public void publishArchived(Document doc) {
        events.publish(new DocumentArchivedEvent(doc));
    }
}

// Listening in Web
@EventListener
public void onDocumentArchived(DocumentArchivedEvent event) {
    // Update UI
}
```

## Module Configuration

### Build Configuration (`build.gradle`)

```gradle
// Global module
configure(globalModule) {
    dependencies {
        compile("com.haulmont.cuba:cuba-global:$cubaVersion")
        compile("org.mongodb:mongo-java-driver:3.12.10")
    }
}

// Core module
configure(coreModule) {
    dependencies {
        compile(globalModule)
        compile("com.haulmont.cuba:cuba-core:$cubaVersion")
        compile("org.flowable:flowable-engine:6.5.0")
        compile("com.amazonaws:aws-java-sdk-s3:1.12.261")
    }
}

// Web module
configure(webModule) {
    dependencies {
        compile(globalModule)
        compile(coreModule)
        compile("com.haulmont.cuba:cuba-web:$cubaVersion")
    }
}
```

## Module Deployment

### Development Deployment
```bash
# Deploy individual modules
./gradlew :app-core:deploy
./gradlew :app-web:deploy
./gradlew :app-portal:deploy

# Deploy all
./gradlew deploy
```

### Production Deployment

**WAR Deployment**:
```bash
# Build WAR files
./gradlew buildWar

# Output:
# build/distributions/war/app-core.war
# build/distributions/war/app.war
# build/distributions/war/app-portal.war
```

**Uber JAR Deployment**:
```bash
# Build single JAR
./gradlew buildUberJar

# Run
java -jar build/distributions/uberJar/app.jar
```

## Module Testing

### Unit Testing
```java
// Test in Core module
@DataJpaTest
public class DocumentServiceTest {
    @Autowired
    private ArchiveServiceBean service;

    @Test
    public void testArchiveDocument() {
        // Test service logic
    }
}
```

### Integration Testing
```java
// Integration test across modules
@SpringBootTest
@AutoConfigureMockMvc
public class DocumentApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    public void testDocumentEndpoint() {
        mockMvc.perform(post("/api/documents/archive")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonContent))
            .andExpect(status().isOk());
    }
}
```

## Best Practices

### 1. Module Isolation
- Keep modules loosely coupled
- Use interfaces for communication
- Avoid circular dependencies

### 2. Service Layer
- Business logic in Core module only
- Thin controllers in Web module
- DTOs for data transfer

### 3. Configuration Management
- Environment-specific properties
- Externalize sensitive configuration
- Use property placeholders

### 4. Testing Strategy
- Unit tests per module
- Integration tests for workflows
- API tests for endpoints

## Next Steps

- Understand [Data Flow](./data-flow.md) between modules
- Review [Entity Model](./entity-model.md) design
- Explore [Integration](./integrations.md) patterns