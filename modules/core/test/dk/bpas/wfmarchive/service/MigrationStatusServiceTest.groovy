package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.testsupport.TestContainer
import dk.bpas.wfmarchive.WfmarchiveTestContainer
import dk.bpas.wfmarchive.entity.MigrationStatus
import dk.bpas.wfmarchive.entity.MigrationStatusEnum
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import static org.junit.jupiter.api.Assertions.*
import static org.mockito.Mockito.*

/**
 * Unit tests for MigrationStatusService.
 * Tests entity persistence, status transitions, concurrent migration tracking, and progress calculation.
 */
class MigrationStatusServiceTest {

    @RegisterExtension
    public static TestContainer container = WfmarchiveTestContainer.Common.INSTANCE

    MigrationStatusServiceBean migrationStatusService
    DataManager dataManager
    Metadata metadata

    @BeforeEach
    void setup() {
        migrationStatusService = new MigrationStatusServiceBean()
        dataManager = mock(DataManager.class)
        metadata = mock(Metadata.class)
        migrationStatusService.dataManager = dataManager
        migrationStatusService.metadata = metadata
    }

    // Test 1: Create migration status
    @Test
    void shouldCreateMigrationStatusWithCorrectInitialValues() {
        def databaseName = "testDatabase"
        def entityName = "FolderKeys"
        def totalRecords = 1000000L

        def mockStatus = createMockMigrationStatus(databaseName, entityName, totalRecords)
        when(metadata.create(MigrationStatus.class)).thenReturn(mockStatus)
        when(dataManager.commit(any(MigrationStatus.class))).thenReturn(mockStatus)

        def result = migrationStatusService.createStatus(databaseName, entityName, totalRecords)

        assertNotNull(result)
        assertEquals(databaseName, result.databaseName)
        assertEquals(entityName, result.entityName)
        assertEquals(totalRecords, result.totalRecords)
        assertEquals(0L, result.migratedRecords)
        assertEquals(0L, result.failedRecords)
        assertEquals(MigrationStatusEnum.RUNNING, result.status)
        assertNotNull(result.startTime)
        assertNull(result.endTime)
    }

    // Test 2: Update progress
    @Test
    void shouldUpdateMigrationProgress() {
        def statusId = UUID.randomUUID()
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 1000L)
        mockStatus.id = statusId

        when(dataManager.load(MigrationStatus.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.id(statusId)).thenReturn(loadContextQuery)
        when(loadContextQuery.optional()).thenReturn(Optional.of(mockStatus))
        when(dataManager.commit(any(MigrationStatus.class))).thenReturn(mockStatus)

        def result = migrationStatusService.updateProgress(statusId, 500L, 10L, UUID.randomUUID())

        assertNotNull(result)
        assertEquals(500L, result.migratedRecords)
        assertEquals(10L, result.failedRecords)
    }

    // Test 3: Status transitions - RUNNING to COMPLETED
    @Test
    void shouldTransitionFromRunningToCompleted() {
        def statusId = UUID.randomUUID()
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 1000L)
        mockStatus.id = statusId
        mockStatus.status = MigrationStatusEnum.RUNNING

        when(dataManager.load(MigrationStatus.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.id(statusId)).thenReturn(loadContextQuery)
        when(loadContextQuery.optional()).thenReturn(Optional.of(mockStatus))
        when(dataManager.commit(any(MigrationStatus.class))).thenAnswer({ invocation ->
            MigrationStatus status = invocation.getArgument(0)
            mockStatus.status = status.status
            mockStatus.endTime = status.endTime
            return mockStatus
        })

        def result = migrationStatusService.completeMigration(statusId)

        assertNotNull(result)
        assertEquals(MigrationStatusEnum.COMPLETED, result.status)
        assertNotNull(result.endTime)
    }

    // Test 4: Status transitions - RUNNING to FAILED
    @Test
    void shouldTransitionFromRunningToFailed() {
        def statusId = UUID.randomUUID()
        def errorMessage = "Connection timeout"
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 1000L)
        mockStatus.id = statusId
        mockStatus.status = MigrationStatusEnum.RUNNING

        when(dataManager.load(MigrationStatus.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.id(statusId)).thenReturn(loadContextQuery)
        when(loadContextQuery.optional()).thenReturn(Optional.of(mockStatus))
        when(dataManager.commit(any(MigrationStatus.class))).thenAnswer({ invocation ->
            MigrationStatus status = invocation.getArgument(0)
            mockStatus.status = status.status
            mockStatus.errorMessage = status.errorMessage
            mockStatus.endTime = status.endTime
            return mockStatus
        })

        def result = migrationStatusService.failMigration(statusId, errorMessage)

        assertNotNull(result)
        assertEquals(MigrationStatusEnum.FAILED, result.status)
        assertEquals(errorMessage, result.errorMessage)
        assertNotNull(result.endTime)
    }

    // Test 5: Status transitions - RUNNING to PAUSED
    @Test
    void shouldTransitionFromRunningToPaused() {
        def statusId = UUID.randomUUID()
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 1000L)
        mockStatus.id = statusId
        mockStatus.status = MigrationStatusEnum.RUNNING

        when(dataManager.load(MigrationStatus.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.id(statusId)).thenReturn(loadContextQuery)
        when(loadContextQuery.optional()).thenReturn(Optional.of(mockStatus))
        when(dataManager.commit(any(MigrationStatus.class))).thenAnswer({ invocation ->
            MigrationStatus status = invocation.getArgument(0)
            mockStatus.status = status.status
            return mockStatus
        })

        def result = migrationStatusService.pauseMigration(statusId)

        assertNotNull(result)
        assertEquals(MigrationStatusEnum.PAUSED, result.status)
        assertNull(result.endTime) // End time should not be set for paused
    }

    // Test 6: Status transitions - PAUSED to RUNNING (Resume)
    @Test
    void shouldTransitionFromPausedToRunning() {
        def statusId = UUID.randomUUID()
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 1000L)
        mockStatus.id = statusId
        mockStatus.status = MigrationStatusEnum.PAUSED

        when(dataManager.load(MigrationStatus.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.id(statusId)).thenReturn(loadContextQuery)
        when(loadContextQuery.optional()).thenReturn(Optional.of(mockStatus))
        when(dataManager.commit(any(MigrationStatus.class))).thenAnswer({ invocation ->
            MigrationStatus status = invocation.getArgument(0)
            mockStatus.status = status.status
            return mockStatus
        })

        def result = migrationStatusService.resumeMigration(statusId)

        assertNotNull(result)
        assertEquals(MigrationStatusEnum.RUNNING, result.status)
    }

    // Test 7: Progress calculation
    @Test
    void shouldCalculateProgressPercentageCorrectly() {
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 1000L)
        mockStatus.migratedRecords = 250L

        def percentage = mockStatus.getProgressPercentage()

        assertEquals(25.0, percentage, 0.01)
    }

    // Test 8: Progress calculation with zero total
    @Test
    void shouldReturnZeroProgressWhenTotalRecordsIsZero() {
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 0L)
        mockStatus.migratedRecords = 0L

        def percentage = mockStatus.getProgressPercentage()

        assertEquals(0.0, percentage, 0.01)
    }

    // Test 9: Get active migrations
    @Test
    void shouldReturnOnlyActiveMigrations() {
        def runningStatus1 = createMockMigrationStatus("db1", "FolderKeys", 1000L)
        runningStatus1.status = MigrationStatusEnum.RUNNING

        def pausedStatus = createMockMigrationStatus("db2", "FolderKeys", 2000L)
        pausedStatus.status = MigrationStatusEnum.PAUSED

        def completedStatus = createMockMigrationStatus("db3", "FolderKeys", 3000L)
        completedStatus.status = MigrationStatusEnum.COMPLETED

        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.query(anyString())).thenReturn(loadContextQuery)
        when(loadContextQuery.parameter(anyString(), any())).thenReturn(loadContextQuery)
        when(loadContextQuery.list()).thenReturn([runningStatus1, pausedStatus])

        def result = migrationStatusService.getActiveMigrations()

        assertNotNull(result)
        assertEquals(2, result.size())
    }

    // Test 10: Get migrations by database
    @Test
    void shouldReturnMigrationsForSpecificDatabase() {
        def database = "testDatabase"
        def mockStatus1 = createMockMigrationStatus(database, "FolderKeys", 1000L)
        def mockStatus2 = createMockMigrationStatus(database, "Documents", 2000L)

        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.query(anyString())).thenReturn(loadContextQuery)
        when(loadContextQuery.parameter(anyString(), any())).thenReturn(loadContextQuery)
        when(loadContextQuery.list()).thenReturn([mockStatus1, mockStatus2])

        def result = migrationStatusService.getMigrationsByDatabase(database)

        assertNotNull(result)
        assertEquals(2, result.size())
        assertTrue(result.every { it.databaseName == database })
    }

    // Test 11: Get status by database and entity
    @Test
    void shouldReturnStatusByDatabaseAndEntity() {
        def database = "testDatabase"
        def entity = "FolderKeys"
        def mockStatus = createMockMigrationStatus(database, entity, 1000L)

        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.query(anyString())).thenReturn(loadContextQuery)
        when(loadContextQuery.parameter(anyString(), any())).thenReturn(loadContextQuery)
        when(loadContextQuery.list()).thenReturn([mockStatus])

        def result = migrationStatusService.getStatusByDatabaseAndEntity(database, entity)

        assertNotNull(result)
        assertEquals(database, result.databaseName)
        assertEquals(entity, result.entityName)
    }

    // Test 12: Last migrated ID for resume capability
    @Test
    void shouldStoreLastMigratedIdForResumeCapability() {
        def statusId = UUID.randomUUID()
        def lastMigratedId = UUID.randomUUID()
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 1000L)
        mockStatus.id = statusId

        when(dataManager.load(MigrationStatus.class)).thenReturn(mock(com.haulmont.cuba.core.global.LoadContext.Query.class))
        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.id(statusId)).thenReturn(loadContextQuery)
        when(loadContextQuery.optional()).thenReturn(Optional.of(mockStatus))
        when(dataManager.commit(any(MigrationStatus.class))).thenAnswer({ invocation ->
            MigrationStatus status = invocation.getArgument(0)
            mockStatus.lastMigratedId = status.lastMigratedId
            return mockStatus
        })

        def result = migrationStatusService.updateProgress(statusId, 500L, 10L, lastMigratedId)

        assertNotNull(result)
        assertEquals(lastMigratedId, result.lastMigratedId)
    }

    // Test 13: Handle null status ID
    @Test
    void shouldReturnNullWhenStatusIdIsNull() {
        def result = migrationStatusService.getStatus(null)
        assertNull(result)
    }

    // Test 14: Handle null database name
    @Test
    void shouldReturnEmptyListWhenDatabaseNameIsNull() {
        def result = migrationStatusService.getMigrationsByDatabase(null)
        assertNotNull(result)
        assertTrue(result.isEmpty())
    }

    // Test 15: Throw exception when updating non-existent status
    @Test
    void shouldThrowExceptionWhenUpdatingNonExistentStatus() {
        def statusId = UUID.randomUUID()

        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.id(statusId)).thenReturn(loadContextQuery)
        when(loadContextQuery.optional()).thenReturn(Optional.empty())

        assertThrows(IllegalArgumentException.class, {
            migrationStatusService.updateProgress(statusId, 500L, 10L, UUID.randomUUID())
        })
    }

    // Test 16: Concurrent migrations tracking
    @Test
    void shouldTrackMultipleConcurrentMigrations() {
        def status1 = createMockMigrationStatus("db1", "FolderKeys", 1000L)
        def status2 = createMockMigrationStatus("db2", "FolderKeys", 2000L)
        def status3 = createMockMigrationStatus("db3", "Documents", 3000L)

        status1.status = MigrationStatusEnum.RUNNING
        status2.status = MigrationStatusEnum.RUNNING
        status3.status = MigrationStatusEnum.PAUSED

        def loadContextQuery = mock(com.haulmont.cuba.core.global.LoadContext.Query.class)
        when(dataManager.load(MigrationStatus.class)).thenReturn(loadContextQuery)
        when(loadContextQuery.query(anyString())).thenReturn(loadContextQuery)
        when(loadContextQuery.parameter(anyString(), any())).thenReturn(loadContextQuery)
        when(loadContextQuery.list()).thenReturn([status1, status2, status3])

        def result = migrationStatusService.getActiveMigrations()

        assertNotNull(result)
        assertEquals(3, result.size())
    }

    // Test 17: Entity status helper methods
    @Test
    void shouldProvideCorrectStatusHelperMethods() {
        def mockStatus = createMockMigrationStatus("testDb", "FolderKeys", 1000L)

        mockStatus.status = MigrationStatusEnum.RUNNING
        assertTrue(mockStatus.isRunning())
        assertFalse(mockStatus.isComplete())
        assertFalse(mockStatus.isFailed())
        assertFalse(mockStatus.isPaused())

        mockStatus.status = MigrationStatusEnum.COMPLETED
        assertFalse(mockStatus.isRunning())
        assertTrue(mockStatus.isComplete())
        assertFalse(mockStatus.isFailed())
        assertFalse(mockStatus.isPaused())

        mockStatus.status = MigrationStatusEnum.FAILED
        assertFalse(mockStatus.isRunning())
        assertFalse(mockStatus.isComplete())
        assertTrue(mockStatus.isFailed())
        assertFalse(mockStatus.isPaused())

        mockStatus.status = MigrationStatusEnum.PAUSED
        assertFalse(mockStatus.isRunning())
        assertFalse(mockStatus.isComplete())
        assertFalse(mockStatus.isFailed())
        assertTrue(mockStatus.isPaused())
    }

    // Helper method to create mock MigrationStatus
    private MigrationStatus createMockMigrationStatus(String databaseName, String entityName, Long totalRecords) {
        def status = new MigrationStatus()
        status.id = UUID.randomUUID()
        status.databaseName = databaseName
        status.entityName = entityName
        status.totalRecords = totalRecords
        status.migratedRecords = 0L
        status.failedRecords = 0L
        status.status = MigrationStatusEnum.RUNNING
        status.startTime = new Date()
        return status
    }
}
