package dk.bpas.wfmarchive.jmx

import dk.bpas.wfmarchive.entity.MigrationStatus
import dk.bpas.wfmarchive.entity.MigrationStatusEnum
import dk.bpas.wfmarchive.service.FolderKeysMigrationService
import dk.bpas.wfmarchive.service.MigrationStatusService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.MockitoAnnotations

import static org.junit.jupiter.api.Assertions.*
import static org.mockito.ArgumentMatchers.*
import static org.mockito.Mockito.*

/**
 * Test class for FolderKeysMigrationControl JMX bean.
 * Tests manual migration control operations via JMX.
 */
class FolderKeysMigrationControlTest {

    @Mock
    private FolderKeysMigrationService migrationService

    @Mock
    private MigrationStatusService migrationStatusService

    @InjectMocks
    private FolderKeysMigrationControl control

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this)
    }

    @Test
    void shouldStartMigrationSuccessfully() {
        // Given: No active migration for database
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(null)

        // When: Start migration
        String result = control.startMigration("testdb", 10000)

        // Then: Migration should be started
        assertTrue(result.contains("Migration started"))
        verify(migrationService, times(1)).migrateByDatabase("testdb", 10000, false)
    }

    @Test
    void shouldNotStartMigrationWhenAlreadyRunning() {
        // Given: Active migration exists
        MigrationStatus runningStatus = createMockMigrationStatus("testdb", MigrationStatusEnum.RUNNING)
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(runningStatus)

        // When: Attempt to start migration
        String result = control.startMigration("testdb", 10000)

        // Then: Should return error message
        assertTrue(result.contains("already running"))
        verify(migrationService, never()).migrateByDatabase(anyString(), anyInt(), anyBoolean())
    }

    @Test
    void shouldResumePausedMigration() {
        // Given: Paused migration exists
        MigrationStatus pausedStatus = createMockMigrationStatus("testdb", MigrationStatusEnum.PAUSED)
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(pausedStatus)

        // When: Resume migration
        String result = control.resumeMigration("testdb")

        // Then: Migration should be resumed
        assertTrue(result.contains("resumed"))
        verify(migrationStatusService, times(1)).resumeMigration(pausedStatus.getId())
        verify(migrationService, times(1)).migrateByDatabase("testdb", 10000, true)
    }

    @Test
    void shouldNotResumeNonPausedMigration() {
        // Given: Running migration exists
        MigrationStatus runningStatus = createMockMigrationStatus("testdb", MigrationStatusEnum.RUNNING)
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(runningStatus)

        // When: Attempt to resume
        String result = control.resumeMigration("testdb")

        // Then: Should return error message
        assertTrue(result.contains("not in PAUSED state"))
        verify(migrationStatusService, never()).resumeMigration(any())
        verify(migrationService, never()).migrateByDatabase(anyString(), anyInt(), anyBoolean())
    }

    @Test
    void shouldPauseMigration() {
        // Given: Running migration exists
        MigrationStatus runningStatus = createMockMigrationStatus("testdb", MigrationStatusEnum.RUNNING)
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(runningStatus)

        // When: Pause migration
        String result = control.pauseMigration("testdb")

        // Then: Migration should be paused
        assertTrue(result.contains("paused"))
        verify(migrationService, times(1)).pauseMigration("testdb")
    }

    @Test
    void shouldNotPauseNonRunningMigration() {
        // Given: No active migration
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(null)

        // When: Attempt to pause
        String result = control.pauseMigration("testdb")

        // Then: Should return error message
        assertTrue(result.contains("No migration found"))
        verify(migrationService, never()).pauseMigration(anyString())
    }

    @Test
    void shouldStopMigration() {
        // Given: Running migration exists
        MigrationStatus runningStatus = createMockMigrationStatus("testdb", MigrationStatusEnum.RUNNING)
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(runningStatus)

        // When: Stop migration
        String result = control.stopMigration("testdb")

        // Then: Migration should be stopped
        assertTrue(result.contains("stopped"))
        verify(migrationStatusService, times(1)).failMigration(
                eq(runningStatus.getId()),
                contains("Stopped by user via JMX")
        )
    }

    @Test
    void shouldVerifyMigration() {
        // Given: Migration service returns verification result
        Map<String, Object> verificationResult = [
                countsMatch: true,
                sqlCount: 1000000L,
                mongoCount: 1000000L,
                discrepancies: []
        ]
        when(migrationService.verifyMigration("testdb")).thenReturn(verificationResult)

        // When: Verify migration
        String result = control.verifyMigration("testdb")

        // Then: Should return verification details
        assertTrue(result.contains("Verification Results"))
        assertTrue(result.contains("Counts Match: true"))
        assertTrue(result.contains("SQL Count: 1000000"))
        assertTrue(result.contains("MongoDB Count: 1000000"))
        verify(migrationService, times(1)).verifyMigration("testdb")
    }

    @Test
    void shouldRollbackMigration() {
        // Given: Completed migration exists
        MigrationStatus completedStatus = createMockMigrationStatus("testdb", MigrationStatusEnum.COMPLETED)
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(completedStatus)

        // When: Rollback migration
        String result = control.rollbackMigration("testdb")

        // Then: Migration should be rolled back
        assertTrue(result.contains("rolled back"))
        verify(migrationService, times(1)).rollbackMigration("testdb")
    }

    @Test
    void shouldGetMigrationProgress() {
        // Given: Active migration with progress
        MigrationStatus status = createMockMigrationStatus("testdb", MigrationStatusEnum.RUNNING)
        when(status.getTotalRecords()).thenReturn(1000000L)
        when(status.getMigratedRecords()).thenReturn(600000L)
        when(status.getFailedRecords()).thenReturn(100L)
        when(migrationStatusService.getStatusByDatabaseAndEntity("testdb", "FolderKeys"))
                .thenReturn(status)

        // When: Get progress
        String result = control.getMigrationProgress("testdb")

        // Then: Should return progress details
        assertTrue(result.contains("Migration Progress"))
        assertTrue(result.contains("Database: testdb"))
        assertTrue(result.contains("Status: RUNNING"))
        assertTrue(result.contains("Total: 1000000"))
        assertTrue(result.contains("Migrated: 600000"))
        assertTrue(result.contains("Failed: 100"))
        assertTrue(result.contains("60.00%"))
    }

    @Test
    void shouldGetAllMigrationsStatus() {
        // Given: Multiple migrations
        MigrationStatus status1 = createMockMigrationStatus("db1", MigrationStatusEnum.RUNNING)
        MigrationStatus status2 = createMockMigrationStatus("db2", MigrationStatusEnum.COMPLETED)
        when(migrationStatusService.getMigrationsByEntity("FolderKeys"))
                .thenReturn([status1, status2])

        // When: Get all status
        String result = control.getAllMigrationsStatus()

        // Then: Should return status for all migrations
        assertTrue(result.contains("FolderKeys Migrations Status"))
        assertTrue(result.contains("db1"))
        assertTrue(result.contains("db2"))
        assertTrue(result.contains("RUNNING"))
        assertTrue(result.contains("COMPLETED"))
    }

    @Test
    void shouldHandleExceptionInStartMigration() {
        // Given: Migration service throws exception
        when(migrationService.migrateByDatabase(anyString(), anyInt(), anyBoolean()))
                .thenThrow(new RuntimeException("Test exception"))

        // When: Start migration
        String result = control.startMigration("testdb", 10000)

        // Then: Should return error message
        assertTrue(result.contains("Failed to start migration"))
        assertTrue(result.contains("Test exception"))
    }

    @Test
    void shouldValidateBatchSize() {
        // When: Start migration with invalid batch size
        String result = control.startMigration("testdb", -1)

        // Then: Should return validation error
        assertTrue(result.contains("Batch size must be greater than 0"))
        verify(migrationService, never()).migrateByDatabase(anyString(), anyInt(), anyBoolean())
    }

    @Test
    void shouldValidateDatabaseName() {
        // When: Start migration with null database name
        String result = control.startMigration(null, 10000)

        // Then: Should return validation error
        assertTrue(result.contains("Database name cannot be null or empty"))
        verify(migrationService, never()).migrateByDatabase(anyString(), anyInt(), anyBoolean())
    }

    // Helper methods

    private MigrationStatus createMockMigrationStatus(String database, MigrationStatusEnum status) {
        MigrationStatus migrationStatus = mock(MigrationStatus.class)
        when(migrationStatus.getId()).thenReturn(UUID.randomUUID())
        when(migrationStatus.getDatabaseName()).thenReturn(database)
        when(migrationStatus.getEntityName()).thenReturn("FolderKeys")
        when(migrationStatus.getStatus()).thenReturn(status)
        when(migrationStatus.getTotalRecords()).thenReturn(1000000L)
        when(migrationStatus.getMigratedRecords()).thenReturn(500000L)
        when(migrationStatus.getFailedRecords()).thenReturn(10L)
        when(migrationStatus.getStartTime()).thenReturn(new Date())
        return migrationStatus
    }
}
