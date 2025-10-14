package dk.bpas.wfmarchive.scheduled

import com.haulmont.cuba.security.app.Authentication
import dk.bpas.wfmarchive.config.FolderKeysMigrationConfig
import dk.bpas.wfmarchive.entity.MigrationStatus
import dk.bpas.wfmarchive.entity.MigrationStatusEnum
import dk.bpas.wfmarchive.service.FolderKeysMigrationService
import dk.bpas.wfmarchive.service.MigrationStatusService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

import javax.inject.Inject
import java.time.LocalDateTime
import java.util.function.Supplier

/**
 * Scheduled task for automated FolderKeys migration execution.
 * Runs during configured nighttime hours to migrate FolderKeys from SQL Server to MongoDB.
 *
 * Execution is controlled by:
 * - wfmarchive.migration.folderkeys.enabled (must be true)
 * - wfmarchive.migration.folderkeys.startHour and endHour (execution time window)
 * - CUBA Scheduler configuration in scheduled-tasks.xml (runs every 30 minutes)
 *
 * The task checks for active migrations and resumes paused migrations if within the time window.
 * If no active migrations exist, it starts a new migration for all databases.
 *
 * Note: This task is invoked by CUBA's scheduler, not Spring's @Scheduled.
 * See modules/core/src/dk/bpas/wfmarchive/scheduled-tasks.xml for schedule configuration.
 */
@Component("wfmarchive_FolderKeysMigrationTask")
class FolderKeysMigrationTask {

    private static final Logger log = LoggerFactory.getLogger(FolderKeysMigrationTask.class)

    @Inject
    private FolderKeysMigrationConfig config

    @Inject
    private FolderKeysMigrationService migrationService

    @Inject
    private MigrationStatusService migrationStatusService

    @Inject
    private Authentication authentication

    // Supplier for current hour - allows testing with different times
    Supplier<Integer> currentHourSupplier = { LocalDateTime.now().getHour() }

    /**
     * Scheduled migration execution.
     * Runs every 30 minutes to check if migration should execute.
     *
     * Invoked by CUBA Scheduler (configured in scheduled-tasks.xml).
     * Schedule: Every 1800 seconds (30 minutes)
     */
    void executeMigration() {
        authentication.begin()
        try {
            // Check if migration is enabled
            if (!config.getEnabled()) {
                log.debug("FolderKeys migration is disabled. Skipping execution.")
                return
            }

            // Check if current time is within execution window
            if (!isWithinTimeWindow()) {
                log.debug("Current time is outside migration execution window. Skipping execution.")
                return
            }

            log.info("FolderKeys migration scheduled task executing...")

            // Check for active migrations
            List<MigrationStatus> activeMigrations = migrationStatusService.getActiveMigrations()
                    .findAll { it.entityName == "FolderKeys" }

            if (activeMigrations.isEmpty()) {
                // No active migrations - start new migration for all databases
                log.info("No active FolderKeys migrations found. Starting new migration for all databases.")
                startNewMigration()
            } else {
                // Check if any migrations are running
                boolean hasRunningMigration = activeMigrations.any { it.status == MigrationStatusEnum.RUNNING }

                if (hasRunningMigration) {
                    log.info("FolderKeys migration is already running. Skipping execution.")
                } else {
                    // Only paused migrations exist - resume them
                    log.info("Found ${activeMigrations.size()} paused FolderKeys migration(s). Resuming...")
                    resumePausedMigrations(activeMigrations)
                }
            }

        } catch (Exception ex) {
            log.error("Error executing FolderKeys migration scheduled task", ex)
        } finally {
            authentication.end()
        }
    }

    /**
     * Check if current time is within the configured execution window.
     *
     * @return true if within window, false otherwise
     */
    private boolean isWithinTimeWindow() {
        int currentHour = currentHourSupplier.get()
        int startHour = config.getStartHour()
        int endHour = config.getEndHour()

        if (startHour < endHour) {
            // Window does not span midnight (e.g., 2:00 to 5:00)
            return currentHour >= startHour && currentHour < endHour
        } else {
            // Window spans midnight (e.g., 22:00 to 6:00)
            return currentHour >= startHour || currentHour < endHour
        }
    }

    /**
     * Start a new migration for all databases.
     */
    private void startNewMigration() {
        try {
            int batchSize = config.getBatchSize()
            log.info("Starting FolderKeys migration for all databases with batch size: {}", batchSize)

            migrationService.migrateAllDatabases(batchSize)

            log.info("FolderKeys migration started successfully")
        } catch (Exception ex) {
            log.error("Failed to start FolderKeys migration", ex)
            throw ex
        }
    }

    /**
     * Resume paused migrations.
     * Actually executes the migration service to continue from where it left off.
     *
     * @param pausedMigrations List of paused migration status records
     */
    private void resumePausedMigrations(List<MigrationStatus> pausedMigrations) {
        int batchSize = config.getBatchSize()

        pausedMigrations.each { migrationStatus ->
            try {
                log.info("Resuming migration for database: {} from last migrated timestamp: {}",
                        migrationStatus.databaseName,
                        migrationStatus.lastMigratedTimestamp)

                // Calculate progress before resuming
                long totalRecords = migrationStatus.totalRecords ?: 0L
                long migratedRecords = migrationStatus.migratedRecords ?: 0L
                long failedRecords = migrationStatus.failedRecords ?: 0L
                double progress = totalRecords > 0 ? (migratedRecords * 100.0 / totalRecords) : 0.0

                log.info("Current progress for {}: {}/{} records ({:.2f}%), {} failed",
                        migrationStatus.databaseName,
                        migratedRecords,
                        totalRecords,
                        progress,
                        failedRecords)

                // Actually execute the migration with resume=true
                migrationService.migrateByDatabase(migrationStatus.databaseName, batchSize, true)

                log.info("Resumed migration successfully for database: {}", migrationStatus.databaseName)

            } catch (Exception ex) {
                log.error("Failed to resume migration for database: {}", migrationStatus.databaseName, ex)
            }
        }
    }
}
