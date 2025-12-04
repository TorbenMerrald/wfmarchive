# Amazon S3 Service

The Amazon S3 Service provides secure file storage and retrieval functionality for WFM Archive, handling document files and attachments in AWS S3 or S3-compatible storage.

## Interface Definition

**Location**: `modules/global/src/dk/bpas/wfmarchive/service/AmazonS3Service.java`
**Implementation**: `modules/core/src/dk/bpas/wfmarchive/service/AmazonS3ServiceBean.java`

```java
public interface AmazonS3Service {
    String NAME = "wfmarchive_AmazonS3Service";

    // Stream operations
    void saveStream(String bucketName, String key, String contentType, InputStream inputStream)
        throws FileStorageException;

    InputStream openStream(String bucketName, String key)
        throws FileStorageException;

    // File operations
    void saveFile(String bucketName, String key, String contentType, byte[] data)
        throws FileStorageException;

    void saveFile(String bucketName, String key, String contentType, InputStream dataStream, long contentLength)
        throws FileStorageException;

    byte[] loadFile(String bucketName, String key)
        throws FileStorageException;

    // File management
    void removeFile(String bucketName, String key)
        throws FileStorageException;

    boolean fileExists(String bucketName, String key);

    // Metadata operations
    String getContentType(String bucketName, String key);

    long getFileSize(String bucketName, String key);

    // URL operations
    String generatePresignedUrl(String bucketName, String key, int expirationMinutes);
}
```

## Core Operations

### 1. File Upload

#### Upload from InputStream
```java
// Upload file from input stream
try (InputStream inputStream = new FileInputStream(file)) {
    s3Service.saveStream(
        "wfmarchive-files",     // bucket name
        "documents/2025/09/invoice-001.pdf",  // S3 key
        "application/pdf",      // content type
        inputStream            // file content
    );
} catch (FileStorageException e) {
    log.error("Failed to upload file to S3: {}", e.getMessage());
    throw new ServiceException("File upload failed", e);
}
```

#### Upload from Byte Array
```java
// Upload file from byte array
byte[] fileData = Files.readAllBytes(file.toPath());
s3Service.saveFile(
    "wfmarchive-files",
    "documents/2025/09/invoice-001.pdf",
    "application/pdf",
    fileData
);
```

#### Upload with Content Length
```java
// Upload with known content length for better performance
try (InputStream inputStream = new FileInputStream(file)) {
    s3Service.saveFile(
        "wfmarchive-files",
        "documents/2025/09/invoice-001.pdf",
        "application/pdf",
        inputStream,
        file.length()  // content length
    );
}
```

### 2. File Download

#### Download as InputStream
```java
// Download file as stream for processing
try (InputStream inputStream = s3Service.openStream("wfmarchive-files", "documents/2025/09/invoice-001.pdf")) {
    // Process file content
    return processDocument(inputStream);
} catch (FileStorageException e) {
    log.error("Failed to download file from S3: {}", e.getMessage());
    throw new ServiceException("File download failed", e);
}
```

#### Download as Byte Array
```java
// Download entire file into memory
byte[] fileData = s3Service.loadFile("wfmarchive-files", "documents/2025/09/invoice-001.pdf");
return new ByteArrayInputStream(fileData);
```

### 3. File Management

#### Check File Existence
```java
// Verify file exists before processing
String bucketName = "wfmarchive-files";
String key = "documents/2025/09/invoice-001.pdf";

if (s3Service.fileExists(bucketName, key)) {
    // Process existing file
    processExistingFile(bucketName, key);
} else {
    throw new FileNotFoundException("File not found in S3: " + key);
}
```

#### Get File Metadata
```java
// Get file information
String contentType = s3Service.getContentType("wfmarchive-files", "documents/2025/09/invoice-001.pdf");
long fileSize = s3Service.getFileSize("wfmarchive-files", "documents/2025/09/invoice-001.pdf");

log.info("File info: type={}, size={} bytes", contentType, fileSize);
```

#### Delete File
```java
// Remove file from S3
try {
    s3Service.removeFile("wfmarchive-files", "documents/2025/09/invoice-001.pdf");
    log.info("File deleted successfully from S3");
} catch (FileStorageException e) {
    log.error("Failed to delete file from S3: {}", e.getMessage());
    throw new ServiceException("File deletion failed", e);
}
```

### 4. Presigned URLs

#### Generate Download URL
```java
// Generate temporary download URL
String downloadUrl = s3Service.generatePresignedUrl(
    "wfmarchive-files",
    "documents/2025/09/invoice-001.pdf",
    60  // expires in 60 minutes
);

// URL can be used for direct download without authentication
return downloadUrl;
```

## Configuration

### S3 Connection Settings
```properties
# AWS S3 Configuration in app.properties
amazonS3.enabled = true
amazonS3.accessKey = ${AWS_ACCESS_KEY_ID}
amazonS3.secretAccessKey = ${AWS_SECRET_ACCESS_KEY}
amazonS3.region = eu-west-1
amazonS3.bucketName = wfmarchive-files

# S3 Performance Settings
amazonS3.connectionTimeout = 60000
amazonS3.socketTimeout = 60000
amazonS3.maxConnections = 50
amazonS3.maxRetries = 3

# S3 URL settings
amazonS3.endpoint = https://s3.eu-west-1.amazonaws.com
amazonS3.pathStyleAccess = false
amazonS3.chunkedEncoding = true
```

### Bucket Structure
```
wfmarchive-files/
├── documents/
│   ├── 2025/
│   │   ├── 01/
│   │   ├── 02/
│   │   └── 09/
│   │       ├── DOC-2025-000001.pdf
│   │       ├── DOC-2025-000002.docx
│   │       └── ...
├── temp/
│   ├── uploads/
│   └── processing/
├── archive/
│   ├── 2024/
│   └── 2023/
└── backups/
    ├── monthly/
    └── yearly/
```

### Lifecycle Policies
```json
{
  "Rules": [
    {
      "ID": "DocumentArchiving",
      "Status": "Enabled",
      "Filter": {"Prefix": "documents/"},
      "Transitions": [
        {
          "Days": 90,
          "StorageClass": "STANDARD_IA"
        },
        {
          "Days": 365,
          "StorageClass": "GLACIER"
        },
        {
          "Days": 2555,
          "StorageClass": "DEEP_ARCHIVE"
        }
      ]
    },
    {
      "ID": "TempCleanup",
      "Status": "Enabled",
      "Filter": {"Prefix": "temp/"},
      "Expiration": {"Days": 7}
    }
  ]
}
```

## Integration Patterns

### 1. Integration with Archive Service
```java
@Service(ArchiveService.NAME)
public class ArchiveServiceBean implements ArchiveService {
    @Inject
    private AmazonS3Service s3Service;

    public Document archiveDocument(DocumentDto dto) {
        try {
            // Generate S3 key
            String s3Key = generateS3Key(dto);

            // Upload file to S3
            s3Service.saveStream(
                bucketName,
                s3Key,
                dto.getContentType(),
                dto.getFileStream()
            );

            // Store metadata with S3 reference
            dto.setS3Key(s3Key);
            return storeMetadata(dto);

        } catch (FileStorageException e) {
            log.error("Failed to archive document: {}", e.getMessage());
            throw new ArchiveException("Document archiving failed", e);
        }
    }
}
```

### 2. Integration with REST Controller
```java
@RestController
public class DocumentsRestController {
    @Autowired
    private AmazonS3Service s3Service;

    @GetMapping("/{tenant}/{archive}/{documentid}")
    public ResponseEntity<InputStreamResource> getDocument(
            @PathVariable String documentid) throws IOException {

        // Get S3 key from metadata
        String s3Key = getS3KeyForDocument(documentid);

        // Stream file from S3
        InputStream inputStream = s3Service.openStream(bucketName, s3Key);
        String contentType = s3Service.getContentType(bucketName, s3Key);

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(contentType))
            .body(new InputStreamResource(inputStream));
    }
}
```

### 3. File Migration Service
```java
@Service("wfmarchive_S3MigrationService")
public class S3MigrationServiceBean {
    @Inject
    private AmazonS3Service s3Service;

    public void migrateToS3(List<Document> documents) {
        for (Document doc : documents) {
            try {
                // Read from local storage
                File localFile = new File(doc.getLocalPath());

                // Upload to S3
                try (InputStream inputStream = new FileInputStream(localFile)) {
                    String s3Key = generateS3Key(doc);
                    s3Service.saveStream(bucketName, s3Key, doc.getContentType(), inputStream);

                    // Update document with S3 reference
                    doc.setS3Key(s3Key);
                    doc.setStorageType("S3");
                    dataManager.commit(doc);

                    // Clean up local file
                    localFile.delete();
                }

            } catch (Exception e) {
                log.error("Failed to migrate document {}: {}", doc.getId(), e.getMessage());
            }
        }
    }
}
```

## Security

### 1. Access Control
```java
// IAM Policy for WFM Archive S3 access
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "s3:GetObject",
        "s3:PutObject",
        "s3:DeleteObject"
      ],
      "Resource": "arn:aws:s3:::wfmarchive-files/*"
    },
    {
      "Effect": "Allow",
      "Action": [
        "s3:ListBucket"
      ],
      "Resource": "arn:aws:s3:::wfmarchive-files"
    }
  ]
}
```

### 2. Encryption
```properties
# Server-side encryption
amazonS3.serverSideEncryption = AES256
amazonS3.kmsKeyId = arn:aws:kms:eu-west-1:123456789012:key/12345678-1234-1234-1234-123456789012

# Client-side encryption (optional)
amazonS3.clientSideEncryption = true
amazonS3.encryptionKey = ${S3_ENCRYPTION_KEY}
```

### 3. Bucket Policies
```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Sid": "DenyInsecureConnections",
      "Effect": "Deny",
      "Principal": "*",
      "Action": "s3:*",
      "Resource": [
        "arn:aws:s3:::wfmarchive-files",
        "arn:aws:s3:::wfmarchive-files/*"
      ],
      "Condition": {
        "Bool": {
          "aws:SecureTransport": "false"
        }
      }
    }
  ]
}
```

## Performance Optimization

### 1. Multipart Upload
```java
// For large files, use multipart upload
public void uploadLargeFile(String bucketName, String key, File file) {
    if (file.length() > 100 * 1024 * 1024) { // > 100MB
        // Use multipart upload
        initiateMultipartUpload(bucketName, key, file);
    } else {
        // Use regular upload
        s3Service.saveFile(bucketName, key, detectContentType(file),
                          new FileInputStream(file), file.length());
    }
}
```

### 2. Connection Pooling
```java
// S3 client configuration for performance
@Configuration
public class S3Configuration {

    @Bean
    public AmazonS3 amazonS3Client() {
        ClientConfiguration clientConfig = new ClientConfiguration();
        clientConfig.setMaxConnections(50);
        clientConfig.setConnectionTimeout(60000);
        clientConfig.setSocketTimeout(60000);
        clientConfig.setRequestTimeout(60000);
        clientConfig.setClientExecutionTimeout(60000);

        return AmazonS3ClientBuilder.standard()
            .withClientConfiguration(clientConfig)
            .withRegion(region)
            .withCredentials(credentialsProvider)
            .build();
    }
}
```

### 3. Caching
```java
// Cache S3 metadata to reduce API calls
@Service
public class S3CacheService {

    @Cacheable(value = "s3Metadata", key = "#bucketName + ':' + #key")
    public S3ObjectMetadata getMetadata(String bucketName, String key) {
        String contentType = s3Service.getContentType(bucketName, key);
        long fileSize = s3Service.getFileSize(bucketName, key);
        return new S3ObjectMetadata(contentType, fileSize);
    }
}
```

## Monitoring and Logging

### 1. CloudWatch Integration
```properties
# CloudWatch metrics
amazonS3.cloudwatch.enabled = true
amazonS3.cloudwatch.namespace = WFMArchive/S3
amazonS3.cloudwatch.metrics = RequestCount,DataTransfer,ErrorRate
```

### 2. Custom Metrics
```java
@Component
public class S3MetricsCollector {
    private final MeterRegistry meterRegistry;
    private final Counter uploadCounter;
    private final Counter downloadCounter;
    private final Timer uploadTimer;

    public S3MetricsCollector(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.uploadCounter = Counter.builder("s3.uploads")
            .description("Number of S3 uploads")
            .register(meterRegistry);
        this.downloadCounter = Counter.builder("s3.downloads")
            .description("Number of S3 downloads")
            .register(meterRegistry);
        this.uploadTimer = Timer.builder("s3.upload.duration")
            .description("S3 upload duration")
            .register(meterRegistry);
    }

    public void recordUpload(long durationMs) {
        uploadCounter.increment();
        uploadTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }
}
```

### 3. Error Tracking
```java
@Component
public class S3ErrorHandler {

    public void handleS3Exception(FileStorageException e) {
        if (e.getCause() instanceof AmazonS3Exception) {
            AmazonS3Exception s3Exception = (AmazonS3Exception) e.getCause();

            switch (s3Exception.getStatusCode()) {
                case 404:
                    log.warn("S3 object not found: {}", s3Exception.getMessage());
                    break;
                case 403:
                    log.error("S3 access denied: {}", s3Exception.getMessage());
                    break;
                case 500:
                    log.error("S3 server error: {}", s3Exception.getMessage());
                    break;
                default:
                    log.error("S3 error: {}", s3Exception.getMessage());
            }
        }
    }
}
```

## Error Handling and Recovery

### 1. Retry Logic
```java
@Component
public class S3RetryService {

    @Retryable(value = {AmazonS3Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void uploadWithRetry(String bucketName, String key, InputStream inputStream) {
        try {
            s3Service.saveStream(bucketName, key, "application/octet-stream", inputStream);
        } catch (AmazonS3Exception e) {
            log.warn("S3 upload failed, retrying: {}", e.getMessage());
            throw e; // Will trigger retry
        }
    }
}
```

### 2. Fallback Storage
```java
@Service
public class FileStorageService {
    @Inject
    private AmazonS3Service s3Service;

    @Value("${storage.fallback.enabled:true}")
    private boolean fallbackEnabled;

    public void storeFile(String key, InputStream inputStream) {
        try {
            // Try S3 first
            s3Service.saveStream(bucketName, key, contentType, inputStream);
        } catch (FileStorageException e) {
            if (fallbackEnabled) {
                log.warn("S3 storage failed, using local fallback: {}", e.getMessage());
                storeFileLocally(key, inputStream);
            } else {
                throw e;
            }
        }
    }
}
```

## Best Practices

### 1. Key Naming Strategy
- Use hierarchical structure: `documents/year/month/filename`
- Include document type: `invoices/2025/09/INV-001.pdf`
- Avoid sequential naming for performance
- Use UUID for uniqueness when needed

### 2. Content Type Detection
```java
// Always set correct content type
String contentType = detectContentType(filename);
s3Service.saveFile(bucketName, key, contentType, fileData);
```

### 3. Resource Management
```java
// Always close streams
try (InputStream inputStream = s3Service.openStream(bucketName, key)) {
    // Process stream
} // Stream automatically closed
```

### 4. Cost Optimization
- Use appropriate storage classes
- Implement lifecycle policies
- Monitor transfer costs
- Use CloudFront for frequently accessed files

### 5. Security
- Use IAM roles instead of access keys when possible
- Enable server-side encryption
- Implement bucket policies
- Regular access auditing

## Troubleshooting

### Common Issues

1. **Access Denied (403)**
   - Check IAM permissions
   - Verify bucket policy
   - Confirm region settings

2. **Connection Timeout**
   - Increase timeout values
   - Check network connectivity
   - Review connection pool settings

3. **File Not Found (404)**
   - Verify S3 key format
   - Check bucket name
   - Confirm file was uploaded successfully

4. **Upload Failures**
   - Check file size limits
   - Verify content type
   - Monitor disk space and memory

## Next Steps

- Review [Archive Service](./archive-service.md) for complete document lifecycle
- Check [Integration Services](./integration-services.md) for external system connectivity
- Explore [Workflow Service](./workflow-service.md) for process automation