# MongoDB Service

The MongoDB Service provides document storage and retrieval functionality for WFM Archive, handling document content, metadata, and search operations.

## Interface Definition

**Location**: `modules/global/src/dk/bpas/wfmarchive/service/MongoService.groovy`
**Implementation**: `modules/core/src/dk/bpas/wfmarchive/service/MongoServiceBean.groovy`

```groovy
public interface MongoService {
    String NAME = "wfmarchive_MongoService"

    // Document retrieval and search
    def getFieldsFromKey(String tenant, String database, String name)
    def getMongoDataCount(String database, LinkedHashMap jsonFilter)
    def getMongoDataPage(String tenant, String database, LinkedHashMap jsonFilter,
                        LinkedHashMap searchFilter, int page, int pageSize, SortOrderEnum sortOrderEnum)
    def getMongoDataOne(String database, String documentid)

    // File operations
    def getTempFilePathFromArchive(String database, String id)

    // Folder and structure management
    Foldertype getFolderTypeFromKey(String tenant, String database, String keyName)
    def restructureFolders(String database, String topFolderName, String folderFieldName)

    // Document operations
    def addCommentToDocument(String database, String documentid, String comment, String username)

    // Database and connection management
    def getMongoDatabase(String database)
    def getCurrentClientSession()

    // Data migration and copying
    def copyInternalField(String database, String internalFieldName, String folderFieldName)
    def copyDocumentsMultiple(String fromDatabaseList, String toDatabase, String nDocuments)
    def copyDocuments(String fromDatabase, String toDatabase, String nDocuments)

    // Index management
    def createIndex(String database, String deleteExisting)
    def createIndexForAllDatabases(String deleteExisting)
}
```

## Core Operations

### 1. Document Storage

Documents are stored in MongoDB with a flexible schema that supports dynamic metadata fields.

#### Document Structure
```javascript
{
  "_id": ObjectId("..."),
  "documentId": "DOC-2025-000001",
  "type": "INVOICE",
  "tenant": "default",
  "archive": "A10",
  "metadata": {
    "invoiceNumber": "INV-2025-001",
    "customerName": "Acme Corp",
    "amount": 1500.00,
    "dueDate": ISODate("2025-10-30")
  },
  "folders": {
    "name": "VENDOR",
    "org": "ACME",
    "key": "4711"
  },
  "internal": {
    "created": ISODate("2025-09-21T10:30:00Z"),
    "createdBy": "john.doe",
    "modified": ISODate("2025-09-21T10:30:00Z"),
    "version": 1
  },
  "files": [
    {
      "filename": "invoice.pdf",
      "contentType": "application/pdf",
      "size": 245760,
      "path": "/temp/files/invoice_12345.pdf"
    }
  ],
  "comments": [
    {
      "text": "Approved for payment",
      "author": "manager",
      "date": ISODate("2025-09-21T11:00:00Z")
    }
  ]
}
```

### 2. Document Retrieval

#### Get Single Document
```groovy
// Usage in service
def document = mongoService.getMongoDataOne("A10", "62a83a7a65cb030b2903e75d")
```

#### Get File Path
```groovy
// Retrieve file path for download
def filePath = mongoService.getTempFilePathFromArchive("A10", "62a83a7a65cb030b2903e75d")
File tempFile = new File(filePath.toString())
```

### 3. Search and Filtering

#### Paginated Search
```groovy
// Search parameters
LinkedHashMap jsonFilter = [
    "metadata.status": "PENDING",
    "metadata.amount": ["\$gt": 1000]
]

LinkedHashMap searchFilter = [
    "folders.name": "VENDOR",
    "folders.key": "4711"
]

// Get page of results
def results = mongoService.getMongoDataPage(
    "default",           // tenant
    "A10",              // database/archive
    jsonFilter,         // metadata filters
    searchFilter,       // folder filters
    1,                  // page number
    25,                 // page size
    SortOrderEnum.ASCENDING  // sort order
)
```

#### Count Documents
```groovy
LinkedHashMap filter = ["metadata.documentType": "INVOICE"]
def count = mongoService.getMongoDataCount("A10", filter)
```

### 4. Folder Management

#### Get Folder Structure
```groovy
// Get folder type configuration
Foldertype folderType = mongoService.getFolderTypeFromKey("default", "A10", "VENDOR")

// Get fields from folder key
def fields = mongoService.getFieldsFromKey("default", "A10", "VENDOR")
```

#### Restructure Folders
```groovy
// Reorganize document folder structure
mongoService.restructureFolders("A10", "INVOICES", "documentType")
```

### 5. Document Comments

#### Add Comment
```groovy
mongoService.addCommentToDocument(
    "A10",                              // database
    "62a83a7a65cb030b2903e75d",        // document ID
    "Document approved for payment",    // comment text
    "manager"                          // username
)
```

### 6. Data Migration

#### Copy Documents Between Archives
```groovy
// Copy specific number of documents
mongoService.copyDocuments(
    "A10",      // from database
    "A11",      // to database
    "100"       // number of documents
)

// Copy from multiple sources
mongoService.copyDocumentsMultiple(
    "A10,A11,A12",  // from database list
    "ARCHIVE",      // to database
    "500"           // number of documents
)
```

#### Copy Internal Fields
```groovy
// Copy internal field to document metadata
mongoService.copyInternalField(
    "A10",                  // database
    "created",              // internal field name
    "creationDate"          // target field name
)
```

### 7. Index Management

#### Create Indexes
```groovy
// Create indexes for specific database
mongoService.createIndex("A10", "true")  // delete existing first

// Create indexes for all databases
mongoService.createIndexForAllDatabases("false")  // keep existing
```

#### Standard Indexes
The service creates these indexes for optimal performance:
```javascript
// Metadata search indexes
db.collection.createIndex({"metadata.invoiceNumber": 1})
db.collection.createIndex({"metadata.customerName": "text"})
db.collection.createIndex({"metadata.dueDate": 1})

// Folder indexes
db.collection.createIndex({"folders.name": 1, "folders.key": 1})

// Internal indexes
db.collection.createIndex({"internal.created": 1})
db.collection.createIndex({"type": 1, "tenant": 1})

// Compound indexes for common queries
db.collection.createIndex({
    "tenant": 1,
    "archive": 1,
    "folders.name": 1,
    "internal.created": -1
})
```

## Configuration

### MongoDB Connection
```properties
# MongoDB settings in app.properties
mongodb.enabled = true
mongodb.host = localhost
mongodb.port = 27017
mongodb.database = wfmarchive
mongodb.username = wfmarchive_user
mongodb.password = ${MONGO_PASSWORD}

# Connection pool settings
mongodb.connectionsPerHost = 100
mongodb.threadsAllowedToBlockForConnectionMultiplier = 5
mongodb.connectTimeout = 10000
mongodb.maxWaitTime = 120000
mongodb.socketTimeout = 0
mongodb.socketKeepAlive = true
```

### Database Collections
```properties
# Collection names
mongodb.collection.documents = documents
mongodb.collection.archives = archives
mongodb.collection.temp = temp_files
mongodb.collection.metadata = metadata
```

## Performance Optimization

### 1. Query Optimization
```groovy
// Efficient filtering using MongoDB operators
LinkedHashMap filter = [
    "metadata.amount": ["\$gte": 1000, "\$lte": 10000],
    "metadata.status": ["\$in": ["PENDING", "APPROVED"]],
    "internal.created": ["\$gte": new Date(2025, 0, 1)]
]
```

### 2. Projection
```groovy
// Only retrieve required fields
LinkedHashMap projection = [
    "documentId": 1,
    "metadata.invoiceNumber": 1,
    "metadata.customerName": 1,
    "internal.created": 1
]
```

### 3. Aggregation Pipeline
For complex queries, the service uses MongoDB aggregation:
```javascript
db.documents.aggregate([
    {$match: {"tenant": "default", "archive": "A10"}},
    {$group: {
        "_id": "$metadata.documentType",
        "count": {$sum: 1},
        "totalAmount": {$sum: "$metadata.amount"}
    }},
    {$sort: {"count": -1}}
])
```

## Error Handling

### Connection Errors
```groovy
try {
    def database = mongoService.getMongoDatabase("A10")
} catch (MongoException e) {
    log.error("Failed to connect to MongoDB: ${e.message}")
    throw new ServiceException("Database unavailable", e)
}
```

### Document Not Found
```groovy
def document = mongoService.getMongoDataOne("A10", documentId)
if (!document) {
    throw new DocumentNotFoundException("Document not found: ${documentId}")
}
```

## Monitoring and Logging

### Connection Monitoring
```groovy
// Check connection status
def session = mongoService.getCurrentClientSession()
if (session?.active) {
    log.info("MongoDB connection active")
} else {
    log.warn("MongoDB connection inactive")
}
```

### Query Performance
```groovy
long startTime = System.currentTimeMillis()
def results = mongoService.getMongoDataPage(tenant, database, filter, searchFilter, page, pageSize, sortOrder)
long executionTime = System.currentTimeMillis() - startTime
log.info("MongoDB query executed in ${executionTime}ms")
```

## Best Practices

### 1. Efficient Filtering
- Use indexed fields for filtering
- Combine filters to reduce result set early
- Use appropriate MongoDB operators ($in, $gte, etc.)

### 2. Pagination
- Always use pagination for large result sets
- Default page size should be reasonable (25-50 items)
- Include total count for UI pagination

### 3. Index Strategy
- Create indexes for frequently queried fields
- Use compound indexes for multi-field queries
- Monitor index usage and performance

### 4. Data Modeling
- Keep documents reasonably sized (< 16MB)
- Use arrays for comments and file references
- Separate large binary data (files) from metadata

### 5. Error Recovery
- Implement retry logic for transient failures
- Validate data before storage
- Handle connection timeouts gracefully

## Integration with Other Services

### Archive Service Integration
```groovy
// Used by ArchiveService for document storage
public class ArchiveServiceBean {
    @Inject
    private MongoService mongoService

    def archiveDocument(DocumentDto dto) {
        // Store in MongoDB
        def documentId = mongoService.storeDocument(dto.metadata)
        return documentId
    }
}
```

### REST API Integration
```groovy
// Used by REST controllers
public class DocumentsRestController {
    @Autowired
    private MongoService mongoService

    def getDocument(String tenant, String archive, String documentId) {
        return mongoService.getMongoDataOne(archive, documentId)
    }
}
```

## Troubleshooting

### Common Issues

1. **Connection Timeout**
   - Check MongoDB server status
   - Verify network connectivity
   - Review connection pool settings

2. **Slow Queries**
   - Check index usage with `explain()`
   - Review query patterns
   - Consider compound indexes

3. **Memory Issues**
   - Monitor document sizes
   - Use projection to limit returned fields
   - Implement proper pagination

4. **Index Maintenance**
   - Regularly rebuild indexes
   - Monitor index fragmentation
   - Remove unused indexes

## Next Steps

- Review [S3 Service](./s3-service.md) for file storage integration
- Check [Archive Service](./archive-service.md) for complete document lifecycle
- Explore [Integration Services](./integration-services.md) for external system connectivity