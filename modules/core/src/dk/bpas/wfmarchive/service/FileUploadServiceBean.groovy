package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataManager
import dk.bpas.wfmarchive.config.WfmArchiveConfig
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.ArchiveService
import dk.bpas.wfmarchive.service.DatabaseService
import groovy.util.logging.Slf4j
import org.apache.commons.io.FileUtils
import org.apache.tika.Tika
import org.bson.Document
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
@Service(FileUploadService.NAME)
class FileUploadServiceBean implements FileUploadService {

    @Inject
    ArchiveService archiveService
    
    @Inject
    DatabaseService databaseService
    
    @Inject
    MultiTenancyTools multiTenancyTools
    
    @Inject
    DataManager dataManager
    
    @Inject
    WfmArchiveConfig wfmArchiveConfig

    @Override
    FileUploadResult processFileUpload(String tenantId, String database, DocumentType documentType, 
                                     File file, String filename, Map<String, Object> metadata) {
        log.info("Processing file upload: {} for document type: {} in database: {}", filename, documentType.name, database)
        
        try {
            // Extract file metadata
            FileMetadata fileMetadata = extractFileMetadata(file, filename)
            log.debug("Extracted metadata - Content type: {}, Size: {} bytes", fileMetadata.contentType, fileMetadata.fileSize)
            
            // Validate file content
            ValidationResult validation = validateFileContent(file, documentType)
            if (!validation.valid) {
                log.warn("File validation failed for {}: {}", filename, validation.errorMessages)
                return FileUploadResult.failure("File validation failed: " + validation.errorMessages.join(", "))
            }
            
            // Transform form data to MongoDB document
            Document transformedMetadata = transformFormData(metadata, documentType)
            log.debug("Transformed metadata contains {} fields", transformedMetadata.size())
            
            // Archive the document
            String documentId = archiveService.AddDocument(
                tenantId, 
                database, 
                documentType, 
                file, 
                filename, 
                fileMetadata.contentType, 
                transformedMetadata
            )
            
            log.info("Successfully archived document with ID: {}", documentId)
            
            // Create success result
            FileUploadResult result = FileUploadResult.success(documentId)
            if (validation.hasWarnings()) {
                result.warningMessages.addAll(validation.warningMessages)
            }
            
            return result
            
        } catch (Exception e) {
            log.error("Failed to process file upload for {}: {}", filename, e.getMessage(), e)
            return FileUploadResult.failure("File processing failed: " + e.getMessage())
        }
    }

    @Override
    ValidationResult validateFileContent(File file, DocumentType documentType) {
        log.debug("Validating file: {} for document type: {}", file.name, documentType.name)
        
        ValidationResult result = new ValidationResult()
        
        if (!file || !file.exists()) {
            result.addError("File does not exist or is not accessible")
            return result
        }
        
        // Check file size
        long fileSize = file.length()
        long maxSize = 50 * 1024 * 1024 // 50MB default limit
        if (fileSize > maxSize) {
            result.addError("File size (${fileSize} bytes) exceeds maximum allowed size (${maxSize} bytes)")
        }
        
        if (fileSize == 0) {
            result.addError("File is empty")
            return result
        }
        
        try {
            // Validate file extension against permitted extensions
            String filename = file.name
            Set<String> permittedExtensions = wfmArchiveConfig.getPermittedExtensions() as Set<String>
            
            if (permittedExtensions && !permittedExtensions.isEmpty()) {
                String fileExtension = getFileExtension(filename)
                if (fileExtension && !permittedExtensions.contains(fileExtension.toLowerCase())) {
                    result.addError("File extension '${fileExtension}' is not permitted. Allowed extensions: ${permittedExtensions.join(', ')}")
                }
            }
            
            // Validate content type using Tika
            Tika tika = new Tika()
            String detectedContentType = tika.detect(file)
            log.debug("Detected content type: {}", detectedContentType)
            
            // Add warning if content type seems unusual
            if (detectedContentType.startsWith("application/octet-stream")) {
                result.addWarning("Could not determine specific file type - detected as binary data")
            }
            
        } catch (Exception e) {
            log.warn("Error during file validation for {}: {}", file.name, e.getMessage(), e)
            result.addWarning("Could not fully validate file content: " + e.getMessage())
        }
        
        log.debug("File validation completed for {} - Valid: {}, Errors: {}, Warnings: {}", 
                 file.name, result.valid, result.errorMessages.size(), result.warningMessages.size())
        
        return result
    }

    @Override
    FileMetadata extractFileMetadata(File file, String filename) {
        log.debug("Extracting metadata from file: {}", filename)
        
        try {
            Tika tika = new Tika()
            String contentType = tika.detect(file)
            long fileSize = file.length()
            
            FileMetadata metadata = new FileMetadata(contentType, filename, fileSize)
            
            // Add additional properties
            metadata.additionalProperties.put("lastModified", new Date(file.lastModified()))
            metadata.additionalProperties.put("originalPath", file.absolutePath)
            
            // Extract file extension
            String extension = getFileExtension(filename)
            if (extension) {
                metadata.additionalProperties.put("fileExtension", extension)
            }
            
            log.debug("Extracted metadata - Type: {}, Size: {}, Extension: {}", 
                     contentType, fileSize, extension)
            
            return metadata
            
        } catch (Exception e) {
            log.error("Failed to extract metadata from file {}: {}", filename, e.getMessage(), e)
            // Return basic metadata even if extraction fails
            return new FileMetadata("application/octet-stream", filename, file.length())
        }
    }

    @Override
    boolean cleanupUploadedFile(File file) {
        if (!file || !file.exists()) {
            log.debug("File cleanup skipped - file does not exist: {}", file?.absolutePath)
            return true
        }
        
        try {
            log.debug("Cleaning up uploaded file: {}", file.absolutePath)
            FileUtils.deleteQuietly(file)
            
            if (file.exists()) {
                log.warn("File still exists after cleanup attempt: {}", file.absolutePath)
                return false
            }
            
            log.debug("Successfully cleaned up file: {}", file.absolutePath)
            return true
            
        } catch (Exception e) {
            log.error("Failed to cleanup uploaded file {}: {}", file.absolutePath, e.getMessage(), e)
            return false
        }
    }

    @Override
    Document transformFormData(Map<String, Object> fieldValues, DocumentType documentType) {
        log.debug("Transforming form data with {} fields for document type: {}", fieldValues.size(), documentType.name)
        
        Document metadata = new Document()
        
        try {
            // Get document fields for reference
            List<DocumentFields> documentFields = dataManager.load(DocumentFields.class)
                .query("select e from wfmarchive_DocumentFields e where e.documenttype=:documenttype")
                .parameter("documenttype", documentType)
                .view("documentFields-view")
                .list()
            
            Map<String, DocumentFields> fieldMap = documentFields.collectEntries { 
                [it.name, it] 
            }
            
            fieldValues.each { fieldName, fieldValue ->
                if (fieldValue != null) {
                    Object transformedValue = transformFieldValue(fieldValue, fieldMap.get(fieldName))
                    metadata.put(fieldName, transformedValue)
                    log.trace("Transformed field {} = {}", fieldName, transformedValue)
                }
            }
            
            log.debug("Transformed {} fields to metadata document", metadata.size())
            return metadata
            
        } catch (Exception e) {
            log.error("Failed to transform form data: {}", e.getMessage(), e)
            
            // Fallback: simple transformation without field type checking
            fieldValues.each { fieldName, fieldValue ->
                if (fieldValue != null) {
                    metadata.put(fieldName, fieldValue.toString())
                }
            }
            
            return metadata
        }
    }
    
    /**
     * Transforms individual field value based on field configuration
     */
    private Object transformFieldValue(Object fieldValue, DocumentFields fieldConfig) {
        if (fieldValue == null) {
            return null
        }
        
        // Handle KeyValueEntity values from SQL lookup fields
        if (fieldValue instanceof KeyValueEntity) {
            KeyValueEntity kve = (KeyValueEntity) fieldValue
            if (fieldConfig?.sqlLookupDefinition?.returnColumn) {
                return kve.getValue(fieldConfig.sqlLookupDefinition.returnColumn)
            } else {
                // Fallback to first available value
                def firstKey = kve.getMetaClass().getProperties().find { it.name != 'class' }?.name
                return firstKey ? kve.getValue(firstKey) : fieldValue.toString()
            }
        }
        
        // For standard values, return as-is (they should already be properly typed)
        return fieldValue
    }
    
    /**
     * Extracts file extension from filename
     */
    private String getFileExtension(String filename) {
        if (!filename || filename.lastIndexOf('.') == -1) {
            return null
        }
        return filename.substring(filename.lastIndexOf('.') + 1)
    }
}