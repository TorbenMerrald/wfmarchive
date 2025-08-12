package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.DocumentType
import org.bson.Document

interface FileUploadService {
    
    String NAME = "wfmarchive_FileUploadService"
    
    /**
     * Processes an uploaded file by archiving it with metadata.
     * This method coordinates with ArchiveService to store the document
     * and handles all business logic related to file processing.
     * 
     * @param tenantId The tenant identifier
     * @param database The database/archive name
     * @param documentType The document type configuration
     * @param file The uploaded file
     * @param filename The original filename
     * @param metadata Map of field names to values extracted from the form
     * @return FileUploadResult containing success status and any error information
     */
    FileUploadResult processFileUpload(String tenantId, String database, DocumentType documentType, 
                                     File file, String filename, Map<String, Object> metadata)
    
    /**
     * Validates file content against document type constraints.
     * Checks file size, type, and other document-specific requirements.
     * 
     * @param file The file to validate
     * @param documentType The document type with validation rules
     * @return ValidationResult with validation status and error messages
     */
    ValidationResult validateFileContent(File file, DocumentType documentType)
    
    /**
     * Extracts metadata from the uploaded file.
     * Uses Tika to detect content type and extract other file properties.
     * 
     * @param file The file to analyze
     * @param filename The original filename
     * @return FileMetadata containing extracted information
     */
    FileMetadata extractFileMetadata(File file, String filename)
    
    /**
     * Safely cleans up temporary uploaded files.
     * Handles file deletion with proper error handling and logging.
     * 
     * @param file The file to cleanup
     * @return true if cleanup was successful, false otherwise
     */
    boolean cleanupUploadedFile(File file)
    
    /**
     * Transforms form field values based on field types and configurations.
     * Handles KeyValueEntity values from SQL lookup fields and other transformations.
     * 
     * @param fieldValues Raw field values from the UI form
     * @param documentType Document type with field definitions
     * @return Document containing properly transformed metadata
     */
    Document transformFormData(Map<String, Object> fieldValues, DocumentType documentType)
    
    /**
     * Result object for file upload operations
     */
    static class FileUploadResult implements Serializable {
        private static final long serialVersionUID = 1L
        
        boolean success
        String documentId
        String errorMessage
        List<String> warningMessages = []
        
        static FileUploadResult success(String documentId) {
            def result = new FileUploadResult()
            result.success = true
            result.documentId = documentId
            return result
        }
        
        static FileUploadResult failure(String errorMessage) {
            def result = new FileUploadResult()
            result.success = false
            result.errorMessage = errorMessage
            return result
        }
    }
    
    /**
     * Result object for validation operations
     */
    static class ValidationResult implements Serializable {
        private static final long serialVersionUID = 1L
        
        boolean valid = true
        List<String> errorMessages = []
        List<String> warningMessages = []
        
        void addError(String message) {
            valid = false
            errorMessages.add(message)
        }
        
        void addWarning(String message) {
            warningMessages.add(message)
        }
        
        boolean hasErrors() {
            return !errorMessages.isEmpty()
        }
        
        boolean hasWarnings() {
            return !warningMessages.isEmpty()
        }
    }
    
    /**
     * File metadata extracted from uploaded files
     */
    static class FileMetadata implements Serializable {
        private static final long serialVersionUID = 1L
        
        String contentType
        String detectedFilename
        long fileSize
        Date uploadDate = new Date()
        Map<String, Object> additionalProperties = [:]
        
        FileMetadata(String contentType, String detectedFilename, long fileSize) {
            this.contentType = contentType
            this.detectedFilename = detectedFilename
            this.fileSize = fileSize
        }
    }
}