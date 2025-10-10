package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.security.app.Authentication
import com.mongodb.client.FindIterable
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import dk.bpas.wfmarchive.config.FolderKeysMigrationConfig
import dk.bpas.wfmarchive.config.ReadSource
import dk.bpas.wfmarchive.config.WriteMode
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.Organization
import groovy.sql.Sql
import org.bson.Document
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.MockitoAnnotations

import java.sql.Connection
import java.util.regex.Pattern

import static org.junit.jupiter.api.Assertions.*
import static org.mockito.ArgumentMatchers.*
import static org.mockito.Mockito.*

class FolderKeysServiceBeanTest {

    @Mock
    private Authentication authentication

    @Mock
    private Persistence persistence

    @Mock
    private Metadata metadata

    @Mock
    private DataManager dataManager

    @Mock
    private FolderKeysMigrationConfig migrationConfig

    @Mock
    private MongoService mongoService

    @Mock
    private Transaction transaction

    @Mock
    private EntityManager entityManager

    @Mock
    private Connection connection

    @Mock
    private MongoDatabase mongoDatabase

    @Mock
    private MongoCollection<Document> mongoCollection

    @Mock
    private FindIterable<Document> findIterable

    @Mock
    private MongoCursor<Document> mongoCursor

    @InjectMocks
    private FolderKeysServiceBean service

    private Foldertype foldertype
    private Organization organization

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this)

        // Setup test data
        foldertype = mock(Foldertype.class)
        when(foldertype.getId()).thenReturn(UUID.randomUUID())
        when(foldertype.getName()).thenReturn("TestFolderType")

        organization = mock(Organization.class)
        when(organization.getId()).thenReturn(UUID.randomUUID())
        when(organization.getName()).thenReturn("TestOrg")
        when(organization.getExternalkey()).thenReturn("EXT123")

        // Setup persistence mocks
        when(persistence.createTransaction()).thenReturn(transaction)
        when(persistence.getEntityManager()).thenReturn(entityManager)
        when(entityManager.getConnection()).thenReturn(connection)
    }

    // Test read operations

    @Test
    void shouldReadFromSQLWhenConfiguredForSQL() {
        // Given
        when(migrationConfig.getReadSource()).thenReturn(ReadSource.SQL)

        // When
        List<KeyValueEntity> result = service.getFolderKeys("tenant1", foldertype, 0, 10, "key", "desc")

        // Then
        verify(persistence).createTransaction()
        verify(entityManager).getConnection()
        verifyNoInteractions(mongoService)
    }

    @Test
    void shouldReadFromMongoDBWhenConfiguredForMongoDB() {
        // Given
        when(migrationConfig.getReadSource()).thenReturn(ReadSource.MONGODB)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.find(any(Document.class))).thenReturn(findIterable)
        when(findIterable.skip(anyInt())).thenReturn(findIterable)
        when(findIterable.limit(anyInt())).thenReturn(findIterable)
        when(findIterable.sort(any(Document.class))).thenReturn(findIterable)
        when(findIterable.iterator()).thenReturn(mongoCursor)
        when(mongoCursor.hasNext()).thenReturn(false)

        // When
        List<KeyValueEntity> result = service.getFolderKeys("tenant1", foldertype, 0, 10, "key", "desc")

        // Then
        verify(mongoService).getMongoDatabase(anyString())
        verify(mongoCollection).find(any(Document.class))
        verify(persistence, never()).createTransaction()
    }

    @Test
    void shouldTranslateLikePatternToMongoRegex() {
        // Given
        when(migrationConfig.getReadSource()).thenReturn(ReadSource.MONGODB)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.find(any(Document.class))).thenReturn(findIterable)
        when(findIterable.skip(anyInt())).thenReturn(findIterable)
        when(findIterable.limit(anyInt())).thenReturn(findIterable)
        when(findIterable.sort(any(Document.class))).thenReturn(findIterable)
        when(findIterable.iterator()).thenReturn(mongoCursor)
        when(mongoCursor.hasNext()).thenReturn(false)

        // When
        service.getFolderKeys("tenant1", foldertype, 0, 10, "test%key", null)

        // Then
        verify(mongoCollection).find(argThat { Document filter ->
            filter.get("key") instanceof Pattern
        })
    }

    @Test
    void shouldHandlePaginationCorrectlyInMongoDB() {
        // Given
        when(migrationConfig.getReadSource()).thenReturn(ReadSource.MONGODB)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.find(any(Document.class))).thenReturn(findIterable)
        when(findIterable.skip(anyInt())).thenReturn(findIterable)
        when(findIterable.limit(anyInt())).thenReturn(findIterable)
        when(findIterable.sort(any(Document.class))).thenReturn(findIterable)
        when(findIterable.iterator()).thenReturn(mongoCursor)
        when(mongoCursor.hasNext()).thenReturn(false)

        int offset = 20
        int pageSize = 15

        // When
        service.getFolderKeys("tenant1", foldertype, offset, pageSize, null, null)

        // Then
        verify(findIterable).skip(offset)
        verify(findIterable).limit(pageSize)
    }

    // Test count operations

    @Test
    void shouldGetCountFromSQLWhenConfiguredForSQL() {
        // Given
        when(migrationConfig.getReadSource()).thenReturn(ReadSource.SQL)

        // When
        Long count = service.getFolderKeysCount("tenant1", foldertype, "key", "desc")

        // Then
        verify(persistence).createTransaction()
        verify(entityManager).getConnection()
        verifyNoInteractions(mongoService)
    }

    @Test
    void shouldGetCountFromMongoDBWhenConfiguredForMongoDB() {
        // Given
        when(migrationConfig.getReadSource()).thenReturn(ReadSource.MONGODB)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.countDocuments(any(Document.class))).thenReturn(100L)

        // When
        Long count = service.getFolderKeysCount("tenant1", foldertype, "key", "desc")

        // Then
        assertEquals(100L, count)
        verify(mongoService).getMongoDatabase(anyString())
        verify(mongoCollection).countDocuments(any(Document.class))
        verify(persistence, never()).createTransaction()
    }

    // Test write operations

    @Test
    void shouldWriteToSQLOnlyWhenConfiguredForSQLOnly() {
        // Given
        when(migrationConfig.getWriteMode()).thenReturn(WriteMode.SQL_ONLY)
        FolderKeys folderKey = createTestFolderKey()

        // When
        service.saveFolderKey(folderKey)

        // Then
        verify(dataManager).commit(folderKey)
        verifyNoInteractions(mongoService)
    }

    @Test
    void shouldDualWriteWhenConfiguredForDualWrite() {
        // Given
        when(migrationConfig.getWriteMode()).thenReturn(WriteMode.DUAL_WRITE)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)

        FolderKeys folderKey = createTestFolderKey()

        // When
        service.saveFolderKey(folderKey)

        // Then
        verify(dataManager).commit(folderKey) // SQL write
        verify(mongoService).getMongoDatabase(anyString()) // MongoDB write setup
        verify(mongoCollection).insertOne(any(Document.class)) // MongoDB write
    }

    @Test
    void shouldWriteToMongoDBOnlyWhenConfiguredForMongoDBOnly() {
        // Given
        when(migrationConfig.getWriteMode()).thenReturn(WriteMode.MONGODB_ONLY)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)

        FolderKeys folderKey = createTestFolderKey()

        // When
        service.saveFolderKey(folderKey)

        // Then
        verify(dataManager, never()).commit(any()) // No SQL write
        verify(mongoService).getMongoDatabase(anyString()) // MongoDB write setup
        verify(mongoCollection).insertOne(any(Document.class)) // MongoDB write
    }

    @Test
    void shouldNotRollbackSQLOnMongoDBFailureInDualWrite() {
        // Given
        when(migrationConfig.getWriteMode()).thenReturn(WriteMode.DUAL_WRITE)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.insertOne(any(Document.class))).thenThrow(new RuntimeException("MongoDB error"))

        FolderKeys folderKey = createTestFolderKey()

        // When
        service.saveFolderKey(folderKey)

        // Then
        verify(dataManager).commit(folderKey) // SQL write should complete
        verify(mongoCollection).insertOne(any(Document.class)) // MongoDB write attempted
        // No exception thrown - MongoDB failure logged but not propagated
    }

    // Test update operations

    @Test
    void shouldUpdateBothSystemsInDualWriteMode() {
        // Given
        when(migrationConfig.getWriteMode()).thenReturn(WriteMode.DUAL_WRITE)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)

        FolderKeys folderKey = createTestFolderKey()
        folderKey.setDescription("Updated description")

        // When
        service.updateFolderKey(folderKey)

        // Then
        verify(dataManager).commit(folderKey) // SQL update
        verify(mongoCollection).replaceOne(any(Document.class), any(Document.class)) // MongoDB update
    }

    // Test delete operations

    @Test
    void shouldDeleteFromBothSystemsInDualWriteMode() {
        // Given
        when(migrationConfig.getWriteMode()).thenReturn(WriteMode.DUAL_WRITE)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)

        FolderKeys folderKey = createTestFolderKey()

        // When
        service.deleteFolderKey(folderKey)

        // Then
        verify(dataManager).remove(folderKey) // SQL delete
        verify(mongoCollection).deleteOne(any(Document.class)) // MongoDB delete
    }

    // Test query translation

    @Test
    void shouldTranslateSortingCorrectly() {
        // Given
        when(migrationConfig.getReadSource()).thenReturn(ReadSource.MONGODB)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.find(any(Document.class))).thenReturn(findIterable)
        when(findIterable.skip(anyInt())).thenReturn(findIterable)
        when(findIterable.limit(anyInt())).thenReturn(findIterable)
        when(findIterable.sort(any(Document.class))).thenReturn(findIterable)
        when(findIterable.iterator()).thenReturn(mongoCursor)
        when(mongoCursor.hasNext()).thenReturn(false)

        // When
        service.getFolderKeys("tenant1", foldertype, 0, 10, null, null)

        // Then
        verify(findIterable).sort(argThat { Document sort ->
            sort.get("foldertype_id") == 1 && sort.get("key") == 1
        })
    }

    @Test
    void shouldHandleNullOrganizationCorrectly() {
        // Given
        when(migrationConfig.getReadSource()).thenReturn(ReadSource.MONGODB)
        when(mongoService.getMongoDatabase(anyString())).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.find(any(Document.class))).thenReturn(findIterable)
        when(findIterable.skip(anyInt())).thenReturn(findIterable)
        when(findIterable.limit(anyInt())).thenReturn(findIterable)
        when(findIterable.sort(any(Document.class))).thenReturn(findIterable)
        when(findIterable.iterator()).thenReturn(mongoCursor)

        Document docWithoutOrg = new Document()
            .append("cuba_id", UUID.randomUUID().toString())
            .append("key", "TEST001")
            .append("description", "Test without org")
            .append("foldertype_id", foldertype.getId().toString())
            .append("foldertype_name", "TestFolderType")

        when(mongoCursor.hasNext()).thenReturn(true, false)
        when(mongoCursor.next()).thenReturn(docWithoutOrg)

        KeyValueEntity keyValueEntity = mock(KeyValueEntity.class)
        when(metadata.create(KeyValueEntity.class)).thenReturn(keyValueEntity)

        // When
        List<KeyValueEntity> results = service.getFolderKeys("tenant1", foldertype, 0, 10, null, null)

        // Then
        assertEquals(1, results.size())
        verify(keyValueEntity, never()).setValue(eq("organization"), any())
        verify(keyValueEntity, never()).setValue(eq("externalkey"), any())
    }

    // Helper methods

    private FolderKeys createTestFolderKey() {
        FolderKeys folderKey = new FolderKeys()
        folderKey.setId(UUID.randomUUID())
        folderKey.setTenantId("tenant1")
        folderKey.setFoldertype(foldertype)
        folderKey.setOrganization(organization)
        folderKey.setKey("TEST001")
        folderKey.setDescription("Test folder key")
        folderKey.setVersion(1)
        folderKey.setCreateTs(new Date())
        folderKey.setCreatedBy("admin")
        return folderKey
    }
}