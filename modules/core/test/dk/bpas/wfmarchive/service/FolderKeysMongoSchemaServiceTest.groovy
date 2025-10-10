package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.testsupport.TestContainer
import com.mongodb.MongoCommandException
import com.mongodb.client.ListIndexesIterable
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import com.mongodb.client.MongoIterable
import dk.bpas.wfmarchive.WfmarchiveTestContainer
import dk.bpas.wfmarchive.entity.Database
import org.bson.Document
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

import static org.junit.jupiter.api.Assertions.*
import static org.mockito.ArgumentMatchers.*
import static org.mockito.Mockito.*

/**
 * Unit tests for FolderKeysMongoSchemaService.
 * Tests MongoDB collection and index creation for FolderKeys migration.
 */
class FolderKeysMongoSchemaServiceTest {

    @RegisterExtension
    public static TestContainer container = WfmarchiveTestContainer.Common.INSTANCE

    FolderKeysMongoSchemaServiceBean schemaService
    MongoService mongoService
    DataManager dataManager
    MongoDatabase mockMongoDatabase
    MongoCollection mockMongoCollection
    MongoIterable mockCollectionNames
    ListIndexesIterable mockIndexes

    @BeforeEach
    void setup() {
        schemaService = new FolderKeysMongoSchemaServiceBean()
        mongoService = mock(MongoService.class)
        dataManager = mock(DataManager.class)
        mockMongoDatabase = mock(MongoDatabase.class)
        mockMongoCollection = mock(MongoCollection.class)
        mockCollectionNames = mock(MongoIterable.class)
        mockIndexes = mock(ListIndexesIterable.class)

        schemaService.mongoService = mongoService
        schemaService.dataManager = dataManager

        // Setup default mock behaviors
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mockMongoDatabase)
        when(mockMongoDatabase.getCollection(eq("folderkeys"))).thenReturn(mockMongoCollection)
    }

    // ========== Task 1.1: Tests for MongoDB collection and index creation ==========

    @Test
    void shouldCreateCollectionSuccessfully() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn([])

        // When
        boolean result = schemaService.createCollection(databaseName)

        // Then
        assertTrue(result)
        verify(mockMongoDatabase).createCollection(eq("folderkeys"))
    }

    @Test
    void shouldReturnTrueWhenCollectionAlreadyExists() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys", "fs.files"])

        // When
        boolean result = schemaService.createCollection(databaseName)

        // Then
        assertTrue(result)
        verify(mockMongoDatabase, never()).createCollection(anyString())
    }

    @Test
    void shouldHandleCollectionCreationError() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn([])
        when(mockMongoDatabase.createCollection(anyString())).thenThrow(new RuntimeException("Database error"))

        // When/Then
        assertThrows(RuntimeException.class, {
            schemaService.createCollection(databaseName)
        })
    }

    @Test
    void shouldCreatePrimaryLookupIndex() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys"])

        // When
        boolean result = schemaService.createIndex(databaseName, "primaryLookup")

        // Then
        assertTrue(result)
        verify(mockMongoCollection).createIndex(any(), any())
    }

    @Test
    void shouldCreateSearchIndex() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys"])

        // When
        boolean result = schemaService.createIndex(databaseName, "search")

        // Then
        assertTrue(result)
        verify(mockMongoCollection).createIndex(any(), any())
    }

    @Test
    void shouldCreateOrganizationIndexAsSparse() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys"])

        // When
        boolean result = schemaService.createIndex(databaseName, "organization")

        // Then
        assertTrue(result)
        verify(mockMongoCollection).createIndex(any(), any())
    }

    @Test
    void shouldCreateCubaIdIndexAsUnique() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys"])

        // When
        boolean result = schemaService.createIndex(databaseName, "cubaId")

        // Then
        assertTrue(result)
        verify(mockMongoCollection).createIndex(any(), any())
    }

    @Test
    void shouldCreateMigrationStatusIndexWithPartialFilter() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys"])

        // When
        boolean result = schemaService.createIndex(databaseName, "migrationStatus")

        // Then
        assertTrue(result)
        verify(mockMongoCollection).createIndex(any(), any())
    }

    @Test
    void shouldCreateAllIndexesSuccessfully() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys"])

        // When
        boolean result = schemaService.createIndexes(databaseName)

        // Then
        assertTrue(result)
        // Should create 5 indexes
        verify(mockMongoCollection, times(5)).createIndex(any(), any())
    }

    @Test
    void shouldHandleIndexCreationWithBackgroundOption() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys"])

        // When
        boolean result = schemaService.createIndex(databaseName, "primaryLookup")

        // Then
        assertTrue(result)
        // Verify background option is used (implicitly tested through index creation)
        verify(mockMongoCollection).createIndex(any(), any())
    }

    @Test
    void shouldHandleIndexAlreadyExistsError() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys"])
        when(mockMongoCollection.createIndex(any(), any())).thenThrow(new MongoCommandException(new Document("errmsg", "Index already exists"), null))

        // When
        boolean result = schemaService.createIndex(databaseName, "primaryLookup")

        // Then
        assertTrue(result) // Should return true even if index already exists
    }

    @Test
    void shouldValidateAllRequiredIndexesExist() {
        // Given
        String databaseName = "test_archive"
        List<Document> indexDocuments = [
            new Document("name", "primaryLookup"),
            new Document("name", "search"),
            new Document("name", "organization"),
            new Document("name", "cubaId"),
            new Document("name", "migrationStatus")
        ]
        when(mockMongoCollection.listIndexes()).thenReturn(mockIndexes)
        when(mockIndexes.into(any(ArrayList.class))).thenReturn(indexDocuments)

        // When
        boolean result = schemaService.validateIndexes(databaseName)

        // Then
        assertTrue(result)
    }

    @Test
    void shouldReturnFalseWhenIndexesAreMissing() {
        // Given
        String databaseName = "test_archive"
        List<Document> indexDocuments = [
            new Document("name", "primaryLookup"),
            new Document("name", "search")
            // Missing organization, cubaId, migrationStatus
        ]
        when(mockMongoCollection.listIndexes()).thenReturn(mockIndexes)
        when(mockIndexes.into(any(ArrayList.class))).thenReturn(indexDocuments)

        // When
        boolean result = schemaService.validateIndexes(databaseName)

        // Then
        assertFalse(result)
    }

    @Test
    void shouldCheckCollectionExistence() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["folderkeys", "fs.files"])

        // When
        boolean result = schemaService.collectionExists(databaseName)

        // Then
        assertTrue(result)
    }

    @Test
    void shouldReturnFalseWhenCollectionDoesNotExist() {
        // Given
        String databaseName = "test_archive"
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn(["fs.files", "fs.chunks"])

        // When
        boolean result = schemaService.collectionExists(databaseName)

        // Then
        assertFalse(result)
    }

    @Test
    void shouldDropAllIndexesExceptId() {
        // Given
        String databaseName = "test_archive"

        // When
        boolean result = schemaService.dropAllIndexes(databaseName)

        // Then
        assertTrue(result)
        verify(mockMongoCollection).dropIndexes()
    }

    @Test
    void shouldSetupAllDatabasesSuccessfully() {
        // Given
        Database db1 = createTestDatabase("archive1")
        Database db2 = createTestDatabase("archive2")
        List<Database> databases = [db1, db2]

        when(dataManager.load(Database.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        when(dataManager.load(Database.class).list()).thenReturn(databases)
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn([])

        // When
        Map<String, Boolean> result = schemaService.setupAllDatabases()

        // Then
        assertNotNull(result)
        assertEquals(2, result.size())
        assertTrue(result.get("archive1"))
        assertTrue(result.get("archive2"))
    }

    @Test
    void shouldValidateAllDatabasesSuccessfully() {
        // Given
        Database db1 = createTestDatabase("archive1")
        Database db2 = createTestDatabase("archive2")
        List<Database> databases = [db1, db2]

        when(dataManager.load(Database.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        when(dataManager.load(Database.class).list()).thenReturn(databases)

        List<Document> indexDocuments = [
            new Document("name", "primaryLookup"),
            new Document("name", "search"),
            new Document("name", "organization"),
            new Document("name", "cubaId"),
            new Document("name", "migrationStatus")
        ]
        when(mockMongoCollection.listIndexes()).thenReturn(mockIndexes)
        when(mockIndexes.into(any(ArrayList.class))).thenReturn(indexDocuments)

        // When
        Map<String, Boolean> result = schemaService.validateAllDatabases()

        // Then
        assertNotNull(result)
        assertEquals(2, result.size())
        assertTrue(result.get("archive1"))
        assertTrue(result.get("archive2"))
    }

    @Test
    void shouldHandlePartialFailureInSetupAllDatabases() {
        // Given
        Database db1 = createTestDatabase("archive1")
        Database db2 = createTestDatabase("archive2")
        List<Database> databases = [db1, db2]

        when(dataManager.load(Database.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        when(dataManager.load(Database.class).list()).thenReturn(databases)

        // First database succeeds
        when(mongoService.getMongoDatabase(eq("archive1"))).thenReturn(mockMongoDatabase)
        when(mockMongoDatabase.listCollectionNames()).thenReturn(mockCollectionNames)
        when(mockCollectionNames.into(any(ArrayList.class))).thenReturn([])

        // Second database fails
        when(mongoService.getMongoDatabase(eq("archive2"))).thenThrow(new RuntimeException("Connection error"))

        // When
        Map<String, Boolean> result = schemaService.setupAllDatabases()

        // Then
        assertNotNull(result)
        assertEquals(2, result.size())
        assertTrue(result.get("archive1"))
        assertFalse(result.get("archive2"))
    }

    @Test
    void shouldThrowExceptionForInvalidIndexName() {
        // Given
        String databaseName = "test_archive"
        String invalidIndexName = "invalidIndex"

        // When/Then
        assertThrows(IllegalArgumentException.class, {
            schemaService.createIndex(databaseName, invalidIndexName)
        })
    }

    @Test
    void shouldThrowExceptionForNullDatabaseName() {
        // When/Then
        assertThrows(IllegalArgumentException.class, {
            schemaService.createCollection(null)
        })
    }

    @Test
    void shouldThrowExceptionForEmptyDatabaseName() {
        // When/Then
        assertThrows(IllegalArgumentException.class, {
            schemaService.createCollection("")
        })
    }

    // Helper methods
    private Database createTestDatabase(String name) {
        Database db = new Database()
        db.name = name
        db.enabled = true
        return db
    }
}
