# Entity Model

## Entity Relationship Diagram

```mermaid
erDiagram
    Organization ||--o{ DocumentType : has
    Organization ||--o{ ExtUser : has
    Organization ||--o{ Database : owns

    DocumentType ||--o{ DocumentFields : contains
    DocumentType ||--o{ ArchivingEvents : triggers
    DocumentType ||--o{ Mapping : uses
    DocumentType ||--o{ RestMapping : uses
    DocumentType ||--o{ DocumentTypeAccessRole : has

    DocumentFields ||--o{ FieldValidationScript : validates
    DocumentFields ||--o{ SqlLookupDefinition : lookups
    DocumentFields ||--|| FieldType : has
    DocumentFields ||--o{ FieldArrayType : contains

    Foldertype ||--o{ FolderKeys : contains
    Foldertype ||--o{ FolderTypeFields : has
    Foldertype ||--o{ FolderPolling : monitors

    Database ||--o{ UserDatabase : assigns
    Database ||--o{ DatabaseAccessRole : secures

    Mapping ||--o{ MappingFields : maps
    Mapping ||--|| Xml : processes

    RestMapping ||--o{ RestMappingFields : maps
    RestMapping ||--|| Rest : processes

    ExtUser ||--o{ UserDatabase : accesses
    ExtUser ||--o{ DocumentTypeAccessRole : granted
    ExtUser ||--o{ DatabaseAccessRole : granted

    Workflows ||--o{ ActivityInstanceData : tracks
    DocumentsForDeletion ||--o{ DeletionLog : logs
```

## Core Entities

### 1. Organization

**Table**: `WFMARCHIVE_ORGANIZATION`

Multi-tenant support for isolating data between organizations.

```java
@Entity(name = "wfmarchive_Organization")
@Table(name = "WFMARCHIVE_ORGANIZATION")
public class Organization extends StandardEntity {
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @Column(name = "CODE", unique = true)
    private String code;

    @Column(name = "ACTIVE")
    private Boolean active = true;

    @OneToMany(mappedBy = "organization")
    private List<DocumentType> documentTypes;

    @OneToMany(mappedBy = "organization")
    private List<ExtUser> users;
}
```

**Key Fields**:
| Field | Type | Description |
|-------|------|-------------|
| name | String | Organization display name |
| code | String | Unique organization code |
| active | Boolean | Organization status |
| settings | Text | JSON configuration |

### 2. DocumentType

**Table**: `WFMARCHIVE_DOCUMENT_TYPE`

Defines document categories and their structure.

```java
@Entity(name = "wfmarchive_DocumentType")
@Table(name = "WFMARCHIVE_DOCUMENT_TYPE")
public class DocumentType extends StandardEntity {
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @NotNull
    @Column(name = "CODE", nullable = false)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ORGANIZATION_ID")
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FOLDER_TYPE_ID")
    private Foldertype folderType;

    @OneToMany(mappedBy = "documentType", cascade = CascadeType.ALL)
    @OrderBy("displayOrder")
    private List<DocumentFields> fields;

    @Column(name = "RETENTION_DAYS")
    private Integer retentionDays;

    @Column(name = "AUTO_ARCHIVE")
    private Boolean autoArchive = false;
}
```

**Relationships**:
- Belongs to Organization (multi-tenant)
- Has many DocumentFields
- Associated with Foldertype
- Can trigger ArchivingEvents

### 3. DocumentFields

**Table**: `WFMARCHIVE_DOCUMENT_FIELDS`

Defines fields within a document type.

```java
@Entity(name = "wfmarchive_DocumentFields")
@Table(name = "WFMARCHIVE_DOCUMENT_FIELDS")
public class DocumentFields extends StandardEntity {
    @NotNull
    @Column(name = "FIELD_NAME", nullable = false)
    private String fieldName;

    @NotNull
    @Column(name = "FIELD_CODE", nullable = false)
    private String fieldCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENT_TYPE_ID")
    private DocumentType documentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FIELD_TYPE_ID")
    private FieldType fieldType;

    @Column(name = "REQUIRED")
    private Boolean required = false;

    @Column(name = "SEARCHABLE")
    private Boolean searchable = true;

    @Column(name = "DEFAULT_VALUE")
    private String defaultValue;

    @Column(name = "VALIDATION_REGEX")
    private String validationRegex;

    @Column(name = "DISPLAY_ORDER")
    private Integer displayOrder;

    @OneToMany(mappedBy = "documentField")
    private List<FieldValidationScript> validations;
}
```

**Field Types**:
- String
- Number (Integer, Decimal)
- Date/DateTime
- Boolean
- Lookup (from SQL/List)
- File reference
- Array types

### 4. Foldertype

**Table**: `WFMARCHIVE_FOLDERTYPE`

Hierarchical folder structure for organizing documents.

```java
@Entity(name = "wfmarchive_Foldertype")
@Table(name = "WFMARCHIVE_FOLDERTYPE")
public class Foldertype extends StandardEntity {
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @Column(name = "PATH")
    private String path;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PARENT_ID")
    private Foldertype parent;

    @OneToMany(mappedBy = "parent")
    private List<Foldertype> children;

    @OneToMany(mappedBy = "folderType")
    private List<FolderKeys> keys;

    @Column(name = "AUTO_CREATE")
    private Boolean autoCreate = false;

    @Column(name = "RETENTION_POLICY")
    private String retentionPolicy;
}
```

### 5. Database

**Table**: `WFMARCHIVE_DATABASE`

External database connection configurations.

```java
@Entity(name = "wfmarchive_Database")
@Table(name = "WFMARCHIVE_DATABASE")
public class Database extends StandardEntity {
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @NotNull
    @Column(name = "CONNECTION_STRING")
    private String connectionString;

    @Column(name = "DRIVER_CLASS")
    private String driverClass;

    @Column(name = "USERNAME")
    private String username;

    @Column(name = "PASSWORD")
    private String password;

    @Column(name = "POOL_SIZE")
    private Integer poolSize = 10;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ORGANIZATION_ID")
    private Organization organization;

    @OneToMany(mappedBy = "database")
    private List<DatabaseAccessRole> accessRoles;
}
```

### 6. ExtUser

**Table**: `SEC_USER` (extended)

Extended user entity with additional fields.

```java
@Entity(name = "wfmarchive_ExtUser")
@Extends(User.class)
@DiscriminatorValue("wfmarchive_ExtUser")
public class ExtUser extends User {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ORGANIZATION_ID")
    private Organization organization;

    @OneToMany(mappedBy = "user")
    private List<UserDatabase> databases;

    @Column(name = "EMPLOYEE_ID")
    private String employeeId;

    @Column(name = "DEPARTMENT")
    private String department;

    @Column(name = "KEYCLOAK_ID")
    private String keycloakId;

    @Column(name = "EXTERNAL_AUTH")
    private Boolean externalAuth = false;
}
```

## Mapping Entities

### 7. Mapping

**Table**: `WFMARCHIVE_MAPPING`

XML to document field mappings.

```java
@Entity(name = "wfmarchive_Mapping")
@Table(name = "WFMARCHIVE_MAPPING")
public class Mapping extends StandardEntity {
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "XML_ID")
    private Xml xml;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENT_TYPE_ID")
    private DocumentType documentType;

    @OneToMany(mappedBy = "mapping", cascade = CascadeType.ALL)
    private List<MappingFields> fields;

    @Column(name = "ACTIVE")
    private Boolean active = true;
}
```

### 8. RestMapping

**Table**: `WFMARCHIVE_REST_MAPPING`

REST API to document field mappings.

```java
@Entity(name = "wfmarchive_RestMapping")
@Table(name = "WFMARCHIVE_REST_MAPPING")
public class RestMapping extends StandardEntity {
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "REST_ID")
    private Rest rest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENT_TYPE_ID")
    private DocumentType documentType;

    @OneToMany(mappedBy = "restMapping", cascade = CascadeType.ALL)
    private List<RestMappingFields> fields;

    @Column(name = "ENDPOINT")
    private String endpoint;
}
```

## Workflow Entities

### 9. Workflows

**Table**: `WFMARCHIVE_WORKFLOWS`

Workflow process definitions.

```java
@Entity(name = "wfmarchive_Workflows")
@Table(name = "WFMARCHIVE_WORKFLOWS")
public class Workflows extends StandardEntity {
    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @Column(name = "PROCESS_KEY", unique = true)
    private String processKey;

    @Column(name = "BPMN_CONTENT")
    @Lob
    private String bpmnContent;

    @Column(name = "ACTIVE")
    private Boolean active = true;

    @Column(name = "VERSION")
    private Integer version;

    @OneToMany(mappedBy = "workflow")
    private List<ActivityInstanceData> activities;
}
```

### 10. ActivityInstanceData

**Table**: `WFMARCHIVE_ACTIVITY_INSTANCE_DATA`

Workflow execution tracking.

```java
@Entity(name = "wfmarchive_ActivityInstanceData")
@Table(name = "WFMARCHIVE_ACTIVITY_INSTANCE_DATA")
public class ActivityInstanceData extends StandardEntity {
    @Column(name = "PROCESS_INSTANCE_ID")
    private String processInstanceId;

    @Column(name = "ACTIVITY_ID")
    private String activityId;

    @Column(name = "ACTIVITY_NAME")
    private String activityName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WORKFLOW_ID")
    private Workflows workflow;

    @Column(name = "START_TIME")
    private Date startTime;

    @Column(name = "END_TIME")
    private Date endTime;

    @Column(name = "STATUS")
    private String status;

    @Column(name = "VARIABLES")
    @Lob
    private String variables;
}
```

## Deletion & Audit Entities

### 11. DocumentsForDeletion

**Table**: `WFMARCHIVE_DOCUMENTS_FOR_DELETION`

Documents marked for deletion.

```java
@Entity(name = "wfmarchive_DocumentsForDeletion")
@Table(name = "WFMARCHIVE_DOCUMENTS_FOR_DELETION")
public class DocumentsForDeletion extends StandardEntity {
    @Column(name = "DOCUMENT_ID", nullable = false)
    private String documentId;

    @Column(name = "DOCUMENT_TYPE")
    private String documentType;

    @Column(name = "DELETION_TYPE")
    private DeletionTypeEnum deletionType;

    @Column(name = "DELETION_METHOD")
    private DeletionMethodEnum deletionMethod;

    @Column(name = "SCHEDULED_DATE")
    private Date scheduledDate;

    @Column(name = "REASON")
    private String reason;

    @OneToMany(mappedBy = "document")
    private List<DeletionLog> logs;
}
```

### 12. DeletionLog

**Table**: `WFMARCHIVE_DELETION_LOG`

Audit trail for document deletions.

```java
@Entity(name = "wfmarchive_DeletionLog")
@Table(name = "WFMARCHIVE_DELETION_LOG")
public class DeletionLog extends StandardEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENT_ID")
    private DocumentsForDeletion document;

    @Column(name = "ACTION")
    private String action;

    @Column(name = "PERFORMED_BY")
    private String performedBy;

    @Column(name = "PERFORMED_AT")
    private Date performedAt;

    @Column(name = "STATUS")
    private String status;

    @Column(name = "DETAILS")
    @Lob
    private String details;
}
```

## Enum Types

### FieldType Enum
```java
public enum FieldType {
    STRING("String"),
    INTEGER("Integer"),
    DECIMAL("Decimal"),
    DATE("Date"),
    DATETIME("DateTime"),
    BOOLEAN("Boolean"),
    LOOKUP("Lookup"),
    FILE("File"),
    ARRAY("Array"),
    JSON("JSON");
}
```

### DeletionTypeEnum
```java
public enum DeletionTypeEnum {
    SCHEDULED("Scheduled"),
    IMMEDIATE("Immediate"),
    RETENTION_POLICY("Retention Policy"),
    USER_REQUEST("User Request"),
    LEGAL_HOLD("Legal Hold");
}
```

### DeletionMethodEnum
```java
public enum DeletionMethodEnum {
    SOFT_DELETE("Soft Delete"),
    HARD_DELETE("Hard Delete"),
    ARCHIVE("Archive"),
    ANONYMIZE("Anonymize");
}
```

## Database Indexes

### Performance Indexes
```sql
-- Document Type indexes
CREATE INDEX idx_doctype_code ON WFMARCHIVE_DOCUMENT_TYPE(CODE);
CREATE INDEX idx_doctype_org ON WFMARCHIVE_DOCUMENT_TYPE(ORGANIZATION_ID);

-- Document Fields indexes
CREATE INDEX idx_docfield_type ON WFMARCHIVE_DOCUMENT_FIELDS(DOCUMENT_TYPE_ID);
CREATE INDEX idx_docfield_code ON WFMARCHIVE_DOCUMENT_FIELDS(FIELD_CODE);

-- User indexes
CREATE INDEX idx_user_org ON SEC_USER(ORGANIZATION_ID);
CREATE INDEX idx_user_keycloak ON SEC_USER(KEYCLOAK_ID);

-- Workflow indexes
CREATE INDEX idx_workflow_key ON WFMARCHIVE_WORKFLOWS(PROCESS_KEY);
CREATE INDEX idx_activity_instance ON WFMARCHIVE_ACTIVITY_INSTANCE_DATA(PROCESS_INSTANCE_ID);
```

## Entity Listeners

### Audit Listener
```java
@Component("wfmarchive_AuditListener")
public class AuditListener implements
    BeforeInsertEntityListener<StandardEntity>,
    BeforeUpdateEntityListener<StandardEntity> {

    @Override
    public void onBeforeInsert(StandardEntity entity) {
        if (entity instanceof Auditable) {
            ((Auditable) entity).setCreatedBy(getCurrentUser());
            ((Auditable) entity).setCreatedDate(new Date());
        }
    }

    @Override
    public void onBeforeUpdate(StandardEntity entity) {
        if (entity instanceof Auditable) {
            ((Auditable) entity).setModifiedBy(getCurrentUser());
            ((Auditable) entity).setModifiedDate(new Date());
        }
    }
}
```

## Data Validation

### Entity Validation
```java
@Entity(name = "wfmarchive_DocumentType")
@ValidDocumentType // Custom validator
public class DocumentType {

    @NotNull(message = "Name is required")
    @Size(min = 1, max = 100)
    private String name;

    @Pattern(regexp = "^[A-Z][A-Z0-9_]*$",
             message = "Code must start with letter and contain only uppercase letters, numbers, and underscores")
    private String code;

    @Min(value = 1, message = "Retention days must be positive")
    @Max(value = 36500, message = "Retention cannot exceed 100 years")
    private Integer retentionDays;
}
```

## Best Practices

1. **Use StandardEntity** - Inherit from StandardEntity for audit fields
2. **Lazy Loading** - Use FetchType.LAZY for relationships
3. **Cascade Operations** - Carefully define cascade types
4. **Unique Constraints** - Add database constraints for business keys
5. **Validation** - Use Bean Validation annotations
6. **Indexes** - Create indexes for frequently queried fields
7. **Soft Deletes** - Use soft delete pattern for audit trail

## Next Steps

- Review [Data Flow](./data-flow.md) patterns
- Explore [Integration](./integrations.md) architecture
- Check [Service Layer](../services/) documentation