package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.testsupport.TestContainer
import dk.bpas.wfmarchive.WfmarchiveTestContainer
import dk.bpas.wfmarchive.config.WfmArchiveConfig
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FieldType
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

import java.nio.file.Files
import java.nio.file.StandardOpenOption

import static org.junit.jupiter.api.Assertions.*
import static org.mockito.Mockito.*

class FileUploadServiceTest {
    
    @RegisterExtension
    public static TestContainer container = WfmarchiveTestContainer.Common.INSTANCE
    
    FileUploadServiceBean fileUploadService
    ArchiveService archiveService
    DatabaseService databaseService
    MultiTenancyTools multiTenancyTools
    DataManager dataManager
    WfmArchiveConfig wfmArchiveConfig
    
    @BeforeEach
    void setup() {
        fileUploadService = new FileUploadServiceBean()
        
        // Mock dependencies
        archiveService = mock(ArchiveService.class)
        databaseService = mock(DatabaseService.class)
        multiTenancyTools = mock(MultiTenancyTools.class)
        dataManager = mock(DataManager.class)
        wfmArchiveConfig = mock(WfmArchiveConfig.class)
        
        fileUploadService.archiveService = archiveService
        fileUploadService.databaseService = databaseService
        fileUploadService.multiTenancyTools = multiTenancyTools
        fileUploadService.dataManager = dataManager
        fileUploadService.wfmArchiveConfig = wfmArchiveConfig
    }
    
    @Test
    void shouldValidateFileContentSuccessfully() {
        // Given
        File testFile = createTestFile("test.pdf", "Valid PDF content")
        DocumentType documentType = createTestDocumentType()
        
        // When
        def result = fileUploadService.validateFileContent(testFile, documentType)
        
        // Then
        assertNotNull(result)
        assertTrue(result.valid)
        assertTrue(result.errorMessages.isEmpty())
        
        // Cleanup
        testFile.delete()
    }
    
    @Test
    void shouldRejectEmptyFile() {
        // Given
        File emptyFile = createTestFile("empty.pdf", "")
        DocumentType documentType = createTestDocumentType()
        
        // When
        def result = fileUploadService.validateFileContent(emptyFile, documentType)
        
        // Then
        assertNotNull(result)
        assertFalse(result.valid)
        assertFalse(result.errorMessages.isEmpty())
        
        // Cleanup
        emptyFile.delete()
    }
    
    @Test
    void shouldExtractFileMetadata() {
        // Given
        File testFile = createTestFile("document.pdf", "Sample document content")
        String filename = "document.pdf"
        
        // When
        def metadata = fileUploadService.extractFileMetadata(testFile, filename)
        
        // Then
        assertNotNull(metadata)
        assertEquals(filename, metadata.detectedFilename)
        assertTrue(metadata.fileSize > 0)
        
        // Cleanup
        testFile.delete()
    }
    
    @Test
    void shouldTransformFormData() {
        // Given
        DocumentType documentType = createTestDocumentType()
        Map<String, Object> formData = [
            "textField": "Test Value",
            "numberField": 123.45,
            "dateField": new Date()
        ]
        
        // Mock the dataManager fluent API chain to return empty list
        def mockFluentLoader = mock(com.haulmont.cuba.core.global.FluentLoader.class)
        def mockFluentQuery = mock(com.haulmont.cuba.core.global.FluentLoader.ByQuery.class)
        when(dataManager.load(DocumentFields.class)).thenReturn(mockFluentLoader)
        when(mockFluentLoader.query(anyString())).thenReturn(mockFluentQuery)
        when(mockFluentQuery.parameter(anyString(), any())).thenReturn(mockFluentQuery)
        when(mockFluentQuery.view(anyString())).thenReturn(mockFluentQuery)
        when(mockFluentQuery.list()).thenReturn(Collections.emptyList())
        
        // When
        def result = fileUploadService.transformFormData(formData, documentType)
        
        // Then
        assertNotNull(result)
        assertEquals("Test Value", result.get("textField"))
        assertEquals(123.45, result.get("numberField"))  // Should preserve original type when no field config
        assertNotNull(result.get("dateField"))
    }
    
    // Helper methods
    private File createTestFile(String filename, String content) {
        File tempFile = File.createTempFile("test", ".tmp")
        tempFile.deleteOnExit()
        
        File namedFile = new File(tempFile.parent, filename)
        tempFile.renameTo(namedFile)
        namedFile.deleteOnExit()
        
        Files.write(namedFile.toPath(), content.bytes, StandardOpenOption.CREATE, StandardOpenOption.WRITE)
        return namedFile
    }
    
    private DocumentType createTestDocumentType() {
        DocumentType documentType = new DocumentType()
        documentType.name = "Test Document Type"
        documentType.description = "Document type for testing"
        return documentType
    }
}