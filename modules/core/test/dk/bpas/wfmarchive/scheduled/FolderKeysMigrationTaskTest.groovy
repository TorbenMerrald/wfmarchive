package dk.bpas.wfmarchive.scheduled

import dk.bpas.wfmarchive.config.FolderKeysMigrationConfig
import dk.bpas.wfmarchive.entity.MigrationStatus
import dk.bpas.wfmarchive.entity.MigrationStatusEnum
import dk.bpas.wfmarchive.service.FolderKeysMigrationService
import dk.bpas.wfmarchive.service.MigrationStatusService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.MockitoAnnotations

import java.time.LocalDateTime

import static org.mockito.ArgumentMatchers.*
import static org.mockito.Mockito.*

/**
 * Test class for FolderKeysMigrationTask scheduled task.
 * Tests scheduled execution, time window validation, and error handling.
 */
class FolderKeysMigrationTaskTest {

    @Mock
    private FolderKeysMigrationConfig config

    @Mock
    private FolderKeysMigrationService migrationService

    @Mock
    private MigrationStatusService migrationStatusService

    @InjectMocks
    private FolderKeysMigrationTask task

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this)
    }

    @Test
    void shouldNotExecuteWhenMigrationDisabled() {
        // Given: Migration is disabled
        when(config.getEnabled()).thenReturn(false)

        // When: Task executes
        task.executeMigration()

        // Then: No migration should be performed
        verify(migrationService, never()).migrateAllDatabases(anyInt())
        verify(config, times(1)).getEnabled()
    }

    @Test
    void shouldNotExecuteOutsideTimeWindow() {
        // Given: Migration is enabled but current time is outside window
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22) // 10 PM
        when(config.getEndHour()).thenReturn(6)    // 6 AM

        // Mock current time as 10 AM (outside window)
        task.currentHourSupplier = { 10 }

        // When: Task executes
        task.executeMigration()

        // Then: No migration should be performed
        verify(migrationService, never()).migrateAllDatabases(anyInt())
    }

    @Test
    void shouldExecuteInsideTimeWindow() {
        // Given: Migration is enabled and current time is inside window
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22) // 10 PM
        when(config.getEndHour()).thenReturn(6)    // 6 AM
        when(config.getBatchSize()).thenReturn(10000)

        // Mock current time as 2 AM (inside window)
        task.currentHourSupplier = { 2 }

        // When: Task executes
        task.executeMigration()

        // Then: Migration should be performed
        verify(migrationService, times(1)).migrateAllDatabases(10000)
    }

    @Test
    void shouldExecuteAtStartHour() {
        // Given: Current time is exactly at start hour
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22)
        when(config.getEndHour()).thenReturn(6)
        when(config.getBatchSize()).thenReturn(10000)

        // Mock current time as 22:00 (start hour)
        task.currentHourSupplier = { 22 }

        // When: Task executes
        task.executeMigration()

        // Then: Migration should be performed
        verify(migrationService, times(1)).migrateAllDatabases(10000)
    }

    @Test
    void shouldNotExecuteAtEndHour() {
        // Given: Current time is exactly at end hour
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22)
        when(config.getEndHour()).thenReturn(6)

        // Mock current time as 6:00 (end hour)
        task.currentHourSupplier = { 6 }

        // When: Task executes
        task.executeMigration()

        // Then: No migration should be performed (end hour is exclusive)
        verify(migrationService, never()).migrateAllDatabases(anyInt())
    }

    @Test
    void shouldHandleTimeWindowSpanningMidnight() {
        // Given: Time window spans midnight (22:00 to 6:00)
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22)
        when(config.getEndHour()).thenReturn(6)
        when(config.getBatchSize()).thenReturn(10000)

        // Test hours throughout the window
        def hoursInWindow = [22, 23, 0, 1, 2, 3, 4, 5]
        def hoursOutsideWindow = [6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21]

        hoursInWindow.each { hour ->
            reset(migrationService)
            task.currentHourSupplier = { hour }
            task.executeMigration()
            verify(migrationService, times(1)).migrateAllDatabases(10000)
        }

        hoursOutsideWindow.each { hour ->
            reset(migrationService)
            task.currentHourSupplier = { hour }
            task.executeMigration()
            verify(migrationService, never()).migrateAllDatabases(anyInt())
        }
    }

    @Test
    void shouldHandleTimeWindowNotSpanningMidnight() {
        // Given: Time window does not span midnight (2:00 to 5:00)
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(2)
        when(config.getEndHour()).thenReturn(5)
        when(config.getBatchSize()).thenReturn(10000)

        // Test hours inside window
        def hoursInWindow = [2, 3, 4]
        hoursInWindow.each { hour ->
            reset(migrationService)
            task.currentHourSupplier = { hour }
            task.executeMigration()
            verify(migrationService, times(1)).migrateAllDatabases(10000)
        }

        // Test hours outside window
        def hoursOutsideWindow = [0, 1, 5, 6, 7, 22, 23]
        hoursOutsideWindow.each { hour ->
            reset(migrationService)
            task.currentHourSupplier = { hour }
            task.executeMigration()
            verify(migrationService, never()).migrateAllDatabases(anyInt())
        }
    }

    @Test
    void shouldHandleServiceException() {
        // Given: Migration is enabled and time is within window
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22)
        when(config.getEndHour()).thenReturn(6)
        when(config.getBatchSize()).thenReturn(10000)
        task.currentHourSupplier = { 23 }

        // When: Migration service throws exception
        when(migrationService.migrateAllDatabases(anyInt()))
                .thenThrow(new RuntimeException("Test exception"))

        // Then: Exception should be caught and logged (no exception propagated)
        task.executeMigration()

        // Verify migration was attempted
        verify(migrationService, times(1)).migrateAllDatabases(10000)
    }

    @Test
    void shouldCheckActiveMigrationsBeforeStarting() {
        // Given: Migration is enabled and within time window
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22)
        when(config.getEndHour()).thenReturn(6)
        when(config.getBatchSize()).thenReturn(10000)
        task.currentHourSupplier = { 23 }

        // And: There is an active migration
        MigrationStatus activeStatus = createMockMigrationStatus("testdb", MigrationStatusEnum.RUNNING)
        when(migrationStatusService.getActiveMigrations()).thenReturn([activeStatus])

        // When: Task executes
        task.executeMigration()

        // Then: Should not start new migration
        verify(migrationService, never()).migrateAllDatabases(anyInt())
    }

    @Test
    void shouldResumeActiveMigrationsIfNoneRunning() {
        // Given: Migration is enabled and within time window
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22)
        when(config.getEndHour()).thenReturn(6)
        when(config.getBatchSize()).thenReturn(10000)
        task.currentHourSupplier = { 23 }

        // And: There are paused migrations but none running
        MigrationStatus pausedStatus = createMockMigrationStatus("testdb", MigrationStatusEnum.PAUSED)
        when(migrationStatusService.getActiveMigrations()).thenReturn([pausedStatus])

        // When: Task executes
        task.executeMigration()

        // Then: Should resume paused migrations
        verify(migrationStatusService, times(1)).resumeMigration(pausedStatus.getId())
    }

    @Test
    void shouldStartNewMigrationIfNoActiveMigrations() {
        // Given: Migration is enabled and within time window
        when(config.getEnabled()).thenReturn(true)
        when(config.getStartHour()).thenReturn(22)
        when(config.getEndHour()).thenReturn(6)
        when(config.getBatchSize()).thenReturn(10000)
        task.currentHourSupplier = { 23 }

        // And: There are no active migrations
        when(migrationStatusService.getActiveMigrations()).thenReturn([])

        // When: Task executes
        task.executeMigration()

        // Then: Should start new migration
        verify(migrationService, times(1)).migrateAllDatabases(10000)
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
