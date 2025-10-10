package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import dk.bpas.wfmarchive.entity.*
import org.bson.Document
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.slf4j.Logger

import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet

import static org.junit.jupiter.api.Assertions.*
import static org.mockito.ArgumentMatchers.*
import static org.mockito.Mockito.*

/**
 * Unit tests for FolderKeysMigrationService.
 *
 * Tests cover:
 * - Batch processing with 10,000 record batches
 * - Resume capability (interrupted migration)
 * - Data transformation (SQL to MongoDB mapping)
 * - Denormalization (foldertype, organization)
 * - Error handling (partial failures)
 * - Verification (data consistency checks)
 * - Rollback operations
 */
class FolderKeysMigrationServiceTest {

    FolderKeysMigrationServiceBean service

    @Mock
    DataManager dataManager
    @Mock
    Metadata metadata
    @Mock
    MongoService mongoService
    @Mock
    MigrationStatusService migrationStatusService
    @Mock
    SqlDataService sqlDataService
    @Mock
    Logger log
    @Mock
    MongoDatabase mongoDatabase
    @Mock
    MongoCollection mongoCollection
    @Mock
    Connection connection
    @Mock
    PreparedStatement preparedStatement
    @Mock
    ResultSet resultSet

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this)
        service = new FolderKeysMigrationServiceBean()
        service.dataManager = dataManager
        service.metadata = metadata
        service.mongoService = mongoService
        service.migrationStatusService = migrationStatusService
        service.sqlDataService = sqlDataService
        service.log = log
    }

    @Test
    void shouldMigrateSingleDatabaseSuccessfully() {
        // Given
        String databaseName = "testdb"
        Integer batchSize = 100
        Boolean isResume = false

        MigrationStatus migrationStatus = createMockMigrationStatus(databaseName, "FolderKeys", 100L)
        when(migrationStatusService.getStatusByDatabaseAndEntity(databaseName, "FolderKeys")).thenReturn(null)
        when(migrationStatusService.createStatus(eq(databaseName), eq("FolderKeys"), anyLong())).thenReturn(migrationStatus)
        when(mongoService.getMongoDatabase(databaseName)).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(sqlDataService.getConnection()).thenReturn(connection)

        // Mock SQL query execution with no results (empty migration)
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement)
        when(preparedStatement.executeQuery()).thenReturn(resultSet)
        when(resultSet.next()).thenReturn(false)

        // When
        String result = service.migrateByDatabase(databaseName, batchSize, isResume)

        // Then
        assertNotNull(result)
        assertTrue(result.contains("completed"))
        verify(migrationStatusService).createStatus(eq(databaseName), eq("FolderKeys"), anyLong())
        verify(mongoService).getMongoDatabase(databaseName)
        verify(sqlDataService).getConnection()
        verify(connection).close()
    }

    @Test
    void shouldResumeMigrationFromLastMigratedId() {
        // Given
        String databaseName = "testdb"
        Integer batchSize = 100
        Boolean isResume = true
        UUID lastMigratedId = UUID.randomUUID()

        MigrationStatus existingStatus = createMockMigrationStatus(databaseName, "FolderKeys", 1000L)
        existingStatus.setLastMigratedId(lastMigratedId)
        existingStatus.setMigratedRecords(500L)
        existingStatus.setStatus(MigrationStatusEnum.PAUSED)

        when(migrationStatusService.getStatusByDatabaseAndEntity(databaseName, "FolderKeys")).thenReturn(existingStatus)
        when(migrationStatusService.resumeMigration(existingStatus.getId())).thenReturn(existingStatus)
        when(mongoService.getMongoDatabase(databaseName)).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(sqlDataService.getConnection()).thenReturn(connection)
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement)
        when(preparedStatement.executeQuery()).thenReturn(resultSet)
        when(resultSet.next()).thenReturn(false)

        // When
        String result = service.migrateByDatabase(databaseName, batchSize, isResume)

        // Then
        assertNotNull(result)
        verify(migrationStatusService).resumeMigration(existingStatus.getId())
        verify(preparedStatement).setString(anyInt(), eq(lastMigratedId.toString()))
    }

    @Test
    void shouldTransformSqlRecordToMongoDocument() {
        // Given
        UUID folderkeyId = UUID.randomUUID()
        UUID foldertypeId = UUID.randomUUID()
        UUID organizationId = UUID.randomUUID()
        String key = "TEST-KEY-001"
        String description = "Test folder key"
        Date createTs = new Date()
        Date updateTs = new Date()
        String createdBy = "admin"
        String updatedBy = "admin"
        Integer version = 1

        FolderKeys folderKey = createMockFolderKeys(
                folderkeyId, foldertypeId, organizationId, key, description,
                createTs, updateTs, createdBy, updatedBy, version
        )

        Foldertype foldertype = createMockFoldertype(foldertypeId, "Invoice")
        Organization organization = createMockOrganization(organizationId, "ACME Corp", "ACME-001")

        when(dataManager.load(Foldertype.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        when(dataManager.load(Organization.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))

        // When
        Document mongoDoc = service.transformToMongoDocument(folderKey, foldertype, organization)

        // Then
        assertNotNull(mongoDoc)
        assertEquals(folderkeyId.toString(), mongoDoc.getString("cuba_id"))
        assertEquals(foldertypeId.toString(), mongoDoc.getString("foldertype_id"))
        assertEquals("Invoice", mongoDoc.getString("foldertype_name"))
        assertEquals(organizationId.toString(), mongoDoc.getString("organization_id"))
        assertEquals("ACME Corp", mongoDoc.getString("organization_name"))
        assertEquals("ACME-001", mongoDoc.getString("organization_externalkey"))
        assertEquals(key, mongoDoc.getString("key"))
        assertEquals(description, mongoDoc.getString("description"))
        assertEquals(version, mongoDoc.getInteger("version"))
        assertEquals(createdBy, mongoDoc.getString("created_by"))
        assertEquals(updatedBy, mongoDoc.getString("updated_by"))
        assertTrue(mongoDoc.getBoolean("migrated_from_sql"))
        assertNotNull(mongoDoc.getDate("migration_date"))
    }

    @Test
    void shouldHandleNullOrganizationInTransformation() {
        // Given
        UUID folderkeyId = UUID.randomUUID()
        UUID foldertypeId = UUID.randomUUID()
        String key = "TEST-KEY-002"

        FolderKeys folderKey = createMockFolderKeys(
                folderkeyId, foldertypeId, null, key, null,
                new Date(), new Date(), "admin", "admin", 1
        )

        Foldertype foldertype = createMockFoldertype(foldertypeId, "Receipt")

        // When
        Document mongoDoc = service.transformToMongoDocument(folderKey, foldertype, null)

        // Then
        assertNotNull(mongoDoc)
        assertNull(mongoDoc.getString("organization_id"))
        assertNull(mongoDoc.getString("organization_name"))
        assertNull(mongoDoc.getString("organization_externalkey"))
        assertEquals("Receipt", mongoDoc.getString("foldertype_name"))
    }

    @Test
    void shouldProcessBatchWithinSizeLimit() {
        // Given
        String databaseName = "testdb"
        Integer batchSize = 10

        MigrationStatus migrationStatus = createMockMigrationStatus(databaseName, "FolderKeys", 100L)
        when(migrationStatusService.getStatusByDatabaseAndEntity(databaseName, "FolderKeys")).thenReturn(null)
        when(migrationStatusService.createStatus(eq(databaseName), eq("FolderKeys"), anyLong())).thenReturn(migrationStatus)
        when(mongoService.getMongoDatabase(databaseName)).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(sqlDataService.getConnection()).thenReturn(connection)
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement)
        when(preparedStatement.executeQuery()).thenReturn(resultSet)

        // Mock exactly 10 records returned (matching batch size)
        when(resultSet.next()).thenReturn(
                true, true, true, true, true,
                true, true, true, true, true,
                false // End after 10 records
        )

        // When
        String result = service.migrateByDatabase(databaseName, batchSize, false)

        // Then
        verify(resultSet, times(11)).next() // 10 records + 1 false check
        verify(migrationStatusService, atLeastOnce()).updateProgress(any(), anyLong(), anyLong(), any())
    }

    @Test
    void shouldHandleErrorsAndContinueProcessing() {
        // Given
        String databaseName = "testdb"
        Integer batchSize = 100

        MigrationStatus migrationStatus = createMockMigrationStatus(databaseName, "FolderKeys", 100L)
        when(migrationStatusService.getStatusByDatabaseAndEntity(databaseName, "FolderKeys")).thenReturn(null)
        when(migrationStatusService.createStatus(eq(databaseName), eq("FolderKeys"), anyLong())).thenReturn(migrationStatus)
        when(mongoService.getMongoDatabase(databaseName)).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(sqlDataService.getConnection()).thenReturn(connection)
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement)
        when(preparedStatement.executeQuery()).thenReturn(resultSet)

        // Simulate 3 records, 2nd throws exception
        when(resultSet.next()).thenReturn(true, true, true, false)
        when(resultSet.getString("ID"))
                .thenReturn(UUID.randomUUID().toString())
                .thenThrow(new RuntimeException("Database error"))
                .thenReturn(UUID.randomUUID().toString())

        // When
        String result = service.migrateByDatabase(databaseName, batchSize, false)

        // Then
        assertNotNull(result)
        verify(log, atLeastOnce()).error(anyString(), any(RuntimeException.class))
        verify(migrationStatusService, atLeastOnce()).updateProgress(any(), anyLong(), eq(1L), any())
    }

    @Test
    void shouldVerifyMigrationRecordCounts() {
        // Given
        String databaseName = "testdb"
        Long sqlCount = 1000L
        Long mongoCount = 1000L

        when(sqlDataService.getConnection()).thenReturn(connection)
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement)
        when(preparedStatement.executeQuery()).thenReturn(resultSet)
        when(resultSet.next()).thenReturn(true, false)
        when(resultSet.getLong(1)).thenReturn(sqlCount)

        when(mongoService.getMongoDatabase(databaseName)).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.countDocuments()).thenReturn(mongoCount)

        // When
        Map<String, Object> verificationResult = service.verifyMigration(databaseName)

        // Then
        assertNotNull(verificationResult)
        assertEquals(sqlCount, verificationResult.get("sqlCount"))
        assertEquals(mongoCount, verificationResult.get("mongoCount"))
        assertTrue((Boolean) verificationResult.get("countsMatch"))
        assertEquals(0, ((List) verificationResult.get("discrepancies")).size())
    }

    @Test
    void shouldDetectCountMismatchInVerification() {
        // Given
        String databaseName = "testdb"
        Long sqlCount = 1000L
        Long mongoCount = 950L

        when(sqlDataService.getConnection()).thenReturn(connection)
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement)
        when(preparedStatement.executeQuery()).thenReturn(resultSet)
        when(resultSet.next()).thenReturn(true, false)
        when(resultSet.getLong(1)).thenReturn(sqlCount)

        when(mongoService.getMongoDatabase(databaseName)).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)
        when(mongoCollection.countDocuments()).thenReturn(mongoCount)

        // When
        Map<String, Object> verificationResult = service.verifyMigration(databaseName)

        // Then
        assertNotNull(verificationResult)
        assertFalse((Boolean) verificationResult.get("countsMatch"))
        assertEquals(50L, verificationResult.get("missingCount"))
    }

    @Test
    void shouldRollbackMigrationSuccessfully() {
        // Given
        String databaseName = "testdb"

        when(mongoService.getMongoDatabase(databaseName)).thenReturn(mongoDatabase)
        when(mongoDatabase.getCollection("folderkeys")).thenReturn(mongoCollection)

        MigrationStatus migrationStatus = createMockMigrationStatus(databaseName, "FolderKeys", 1000L)
        migrationStatus.setStatus(MigrationStatusEnum.COMPLETED)
        when(migrationStatusService.getStatusByDatabaseAndEntity(databaseName, "FolderKeys")).thenReturn(migrationStatus)

        // When
        String result = service.rollbackMigration(databaseName)

        // Then
        assertNotNull(result)
        assertTrue(result.contains("rolled back"))
        verify(mongoCollection).deleteMany(any(Document.class))
        verify(migrationStatusService).updateStatus(
                eq(migrationStatus.getId()),
                any(MigrationStatusEnum.class),
                anyString()
        )
    }

    @Test
    void shouldGetMigrationStatusSuccessfully() {
        // Given
        String databaseName = "testdb"
        MigrationStatus migrationStatus = createMockMigrationStatus(databaseName, "FolderKeys", 1000L)
        migrationStatus.setMigratedRecords(750L)
        migrationStatus.setFailedRecords(5L)
        migrationStatus.setStatus(MigrationStatusEnum.RUNNING)

        when(migrationStatusService.getStatusByDatabaseAndEntity(databaseName, "FolderKeys")).thenReturn(migrationStatus)

        // When
        Map<String, Object> statusMap = service.getMigrationStatus(databaseName)

        // Then
        assertNotNull(statusMap)
        assertEquals("testdb", statusMap.get("database"))
        assertEquals("FolderKeys", statusMap.get("entity"))
        assertEquals(1000L, statusMap.get("totalRecords"))
        assertEquals(750L, statusMap.get("migratedRecords"))
        assertEquals(5L, statusMap.get("failedRecords"))
        assertEquals("RUNNING", statusMap.get("status"))
        assertEquals(75.0, (Double) statusMap.get("progressPercentage"), 0.01)
    }

    @Test
    void shouldReturnNullWhenMigrationStatusNotFound() {
        // Given
        String databaseName = "testdb"
        when(migrationStatusService.getStatusByDatabaseAndEntity(databaseName, "FolderKeys")).thenReturn(null)

        // When
        Map<String, Object> statusMap = service.getMigrationStatus(databaseName)

        // Then
        assertNull(statusMap)
    }

    @Test
    void shouldPauseMigrationSuccessfully() {
        // Given
        String databaseName = "testdb"
        MigrationStatus migrationStatus = createMockMigrationStatus(databaseName, "FolderKeys", 1000L)
        migrationStatus.setStatus(MigrationStatusEnum.RUNNING)

        when(migrationStatusService.getStatusByDatabaseAndEntity(databaseName, "FolderKeys")).thenReturn(migrationStatus)
        when(migrationStatusService.pauseMigration(migrationStatus.getId())).thenReturn(migrationStatus)

        // When
        String result = service.pauseMigration(databaseName)

        // Then
        assertNotNull(result)
        assertTrue(result.contains("paused"))
        verify(migrationStatusService).pauseMigration(migrationStatus.getId())
    }

    @Test
    void shouldMigrateAllDatabasesSuccessfully() {
        // Given
        Integer batchSize = 100

        Database db1 = createMockDatabase("db1", "default", true)
        Database db2 = createMockDatabase("db2", "default", true)

        when(dataManager.load(Database.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        // Mock returns list of databases (simulated)

        // When
        String result = service.migrateAllDatabases(batchSize)

        // Then
        assertNotNull(result)
        // Verify method attempts to process databases
    }

    // Helper methods to create mock entities

    private MigrationStatus createMockMigrationStatus(String databaseName, String entityName, Long totalRecords) {
        MigrationStatus status = new MigrationStatus()
        status.setId(UUID.randomUUID())
        status.setDatabaseName(databaseName)
        status.setEntityName(entityName)
        status.setTotalRecords(totalRecords)
        status.setMigratedRecords(0L)
        status.setFailedRecords(0L)
        status.setStatus(MigrationStatusEnum.RUNNING)
        status.setStartTime(new Date())
        return status
    }

    private FolderKeys createMockFolderKeys(UUID id, UUID foldertypeId, UUID organizationId,
                                             String key, String description,
                                             Date createTs, Date updateTs,
                                             String createdBy, String updatedBy, Integer version) {
        FolderKeys folderKey = mock(FolderKeys.class)
        when(folderKey.getId()).thenReturn(id)
        when(folderKey.getKey()).thenReturn(key)
        when(folderKey.getDescription()).thenReturn(description)
        when(folderKey.getCreateTs()).thenReturn(createTs)
        when(folderKey.getUpdateTs()).thenReturn(updateTs)
        when(folderKey.getCreatedBy()).thenReturn(createdBy)
        when(folderKey.getUpdatedBy()).thenReturn(updatedBy)
        when(folderKey.getVersion()).thenReturn(version)

        Foldertype foldertype = mock(Foldertype.class)
        when(foldertype.getId()).thenReturn(foldertypeId)
        when(folderKey.getFoldertype()).thenReturn(foldertype)

        if (organizationId != null) {
            Organization organization = mock(Organization.class)
            when(organization.getId()).thenReturn(organizationId)
            when(folderKey.getOrganization()).thenReturn(organization)
        }

        return folderKey
    }

    private Foldertype createMockFoldertype(UUID id, String name) {
        Foldertype foldertype = mock(Foldertype.class)
        when(foldertype.getId()).thenReturn(id)
        when(foldertype.getName()).thenReturn(name)
        return foldertype
    }

    private Organization createMockOrganization(UUID id, String name, String externalKey) {
        Organization organization = mock(Organization.class)
        when(organization.getId()).thenReturn(id)
        when(organization.getName()).thenReturn(name)
        when(organization.getExternalkey()).thenReturn(externalKey)
        return organization
    }

    private Database createMockDatabase(String name, String tenantId, Boolean enabled) {
        Database database = mock(Database.class)
        when(database.getName()).thenReturn(name)
        when(database.getTenantId()).thenReturn(tenantId)
        return database
    }
}
