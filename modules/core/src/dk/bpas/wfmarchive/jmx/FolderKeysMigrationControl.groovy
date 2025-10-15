package dk.bpas.wfmarchive.jmx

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
import java.text.SimpleDateFormat
import java.util.concurrent.TimeUnit

/**
 * JMX MBean implementation for FolderKeys migration control and monitoring.
 * Provides manual control operations for migration execution and detailed status reporting.
 */
@Component("wfmarchive_FolderKeysMigrationControl")
class FolderKeysMigrationControl implements FolderKeysMigrationControlMBean {

    private static final Logger log = LoggerFactory.getLogger(FolderKeysMigrationControl.class)
    private static final String ENTITY_NAME = "FolderKeys"

    @Inject
    private FolderKeysMigrationService migrationService

    @Inject
    private MigrationStatusService migrationStatusService

    @Inject
    private FolderKeysMigrationConfig config

    @Inject
    private Authentication authentication

    @Override
    String startMigration(String database, int batchSize) {
        authentication.begin()
        try {
            // Validate inputs
            if (database == null || database.trim().isEmpty()) {
                return "ERROR: Database name cannot be null or empty"
            }
            if (batchSize <= 0) {
                return "ERROR: Batch size must be greater than 0, got: ${batchSize}"
            }

            log.info("Starting migration for database: {} with batch size: {}", database, batchSize)

            // Check if migration already exists
            MigrationStatus existing = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)
            if (existing != null && existing.status == MigrationStatusEnum.RUNNING) {
                return "ERROR: Migration for database '${database}' is already running"
            }

            // Determine if we should resume an existing migration or start fresh
            boolean isResume = (existing != null && !existing.isComplete())

            if (isResume) {
                log.info("Resuming existing migration for database: {} from last migrated timestamp: {}",
                        database, existing.lastMigratedTimestamp)
            } else {
                log.info("Starting new migration for database: {}", database)
            }

            // Start or resume migration
            String result = migrationService.migrateByDatabase(database, batchSize, isResume)

            log.info("Migration completed successfully for database: {}", database)
            return "SUCCESS: ${result}"

        } catch (Exception ex) {
            log.error("Failed to start migration for database: {}", database, ex)
            return "FAILED: Failed to start migration for database '${database}': ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String startMigration(String database) {
        return startMigration(database, config.getBatchSize())
    }

    @Override
    String stopMigration(String database) {
        authentication.begin()
        try {
            if (database == null || database.trim().isEmpty()) {
                return "ERROR: Database name cannot be null or empty"
            }

            log.info("Stopping migration for database: {}", database)

            MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)
            if (status == null) {
                return "ERROR: No migration found for database '${database}'"
            }

            if (status.status != MigrationStatusEnum.RUNNING && status.status != MigrationStatusEnum.PAUSED) {
                return "ERROR: Migration for database '${database}' is not active (current status: ${status.status})"
            }

            // Mark as failed to prevent automatic resume
            migrationStatusService.failMigration(status.id, "Stopped by user via JMX")

            log.info("Migration stopped for database: {}", database)
            return "SUCCESS: Migration stopped for database '${database}'"

        } catch (Exception ex) {
            log.error("Failed to stop migration for database: {}", database, ex)
            return "FAILED: Failed to stop migration for database '${database}': ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String pauseMigration(String database) {
        authentication.begin()
        try {
            if (database == null || database.trim().isEmpty()) {
                return "ERROR: Database name cannot be null or empty"
            }

            log.info("Pausing migration for database: {}", database)

            MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)
            if (status == null) {
                return "ERROR: No migration found for database '${database}'"
            }

            if (status.status != MigrationStatusEnum.RUNNING) {
                return "ERROR: Migration for database '${database}' is not running (current status: ${status.status})"
            }

            migrationService.pauseMigration(database)

            log.info("Migration paused for database: {}", database)
            return "SUCCESS: Migration paused for database '${database}'"

        } catch (Exception ex) {
            log.error("Failed to pause migration for database: {}", database, ex)
            return "FAILED: Failed to pause migration for database '${database}': ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String resumeMigration(String database) {
        authentication.begin()
        try {
            if (database == null || database.trim().isEmpty()) {
                return "ERROR: Database name cannot be null or empty"
            }

            log.info("Resuming migration for database: {}", database)

            MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)
            if (status == null) {
                return "ERROR: No migration found for database '${database}'"
            }

            if (status.status != MigrationStatusEnum.PAUSED) {
                return "ERROR: Migration for database '${database}' is not in PAUSED state (current status: ${status.status})"
            }

            // Resume migration
            migrationStatusService.resumeMigration(status.id)
            String result = migrationService.migrateByDatabase(database, config.getBatchSize(), true)

            log.info("Migration resumed and completed for database: {}", database)
            return "SUCCESS: ${result}"

        } catch (Exception ex) {
            log.error("Failed to resume migration for database: {}", database, ex)
            return "FAILED: Failed to resume migration for database '${database}': ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String getMigrationProgress(String database) {
        authentication.begin()
        try {
            if (database == null || database.trim().isEmpty()) {
                return "ERROR: Database name cannot be null or empty"
            }

            MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)
            if (status == null) {
                return "No migration found for database '${database}'"
            }

            return formatMigrationStatus(status)

        } catch (Exception ex) {
            log.error("Failed to get migration progress for database: {}", database, ex)
            return "FAILED: Failed to get migration progress: ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String getAllMigrationsStatus() {
        authentication.begin()
        try {
            List<MigrationStatus> allMigrations = migrationStatusService.getMigrationsByEntity(ENTITY_NAME)

            if (allMigrations.isEmpty()) {
                return "No FolderKeys migrations found"
            }

            StringBuilder sb = new StringBuilder()
            sb.append("FolderKeys Migrations Status\n")
            sb.append("============================\n\n")

            allMigrations.each { status ->
                sb.append(formatMigrationStatus(status))
                sb.append("\n")
                sb.append("----------------------------\n\n")
            }

            // Summary statistics
            int running = allMigrations.count { it.status == MigrationStatusEnum.RUNNING }
            int paused = allMigrations.count { it.status == MigrationStatusEnum.PAUSED }
            int completed = allMigrations.count { it.status == MigrationStatusEnum.COMPLETED }
            int failed = allMigrations.count { it.status == MigrationStatusEnum.FAILED }

            sb.append("Summary:\n")
            sb.append("  Running: ${running}\n")
            sb.append("  Paused: ${paused}\n")
            sb.append("  Completed: ${completed}\n")
            sb.append("  Failed: ${failed}\n")

            return sb.toString()

        } catch (Exception ex) {
            log.error("Failed to get all migrations status", ex)
            return "FAILED: Failed to get migrations status: ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String verifyMigration(String database) {
        authentication.begin()
        try {
            if (database == null || database.trim().isEmpty()) {
                return "ERROR: Database name cannot be null or empty"
            }

            log.info("Verifying migration for database: {}", database)

            Map<String, Object> result = migrationService.verifyMigration(database)

            StringBuilder sb = new StringBuilder()
            sb.append("Verification Results for Database: ${database}\n")
            sb.append("==========================================\n\n")
            sb.append("Counts Match: ${result.countsMatch}\n")
            sb.append("SQL Count: ${result.sqlCount}\n")
            sb.append("MongoDB Count: ${result.mongoCount}\n\n")

            if (result.discrepancies && !result.discrepancies.isEmpty()) {
                sb.append("Discrepancies Found: ${result.discrepancies.size()}\n")
                sb.append("Sample Discrepancies:\n")
                result.discrepancies.take(10).each { discrepancy ->
                    sb.append("  - Record ${discrepancy.cubaId}: ${discrepancy.field} mismatch\n")
                    sb.append("    SQL: ${discrepancy.sqlValue}\n")
                    sb.append("    MongoDB: ${discrepancy.mongoValue}\n")
                }
            } else {
                sb.append("No discrepancies found\n")
            }

            log.info("Verification completed for database: {}", database)
            return sb.toString()

        } catch (Exception ex) {
            log.error("Failed to verify migration for database: {}", database, ex)
            return "FAILED: Failed to verify migration for database '${database}': ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String rollbackMigration(String database) {
        authentication.begin()
        try {
            if (database == null || database.trim().isEmpty()) {
                return "ERROR: Database name cannot be null or empty"
            }

            log.warn("Rolling back migration for database: {} (WARNING: This cannot be undone)", database)

            migrationService.rollbackMigration(database)

            log.info("Migration rolled back for database: {}", database)
            return "SUCCESS: Migration rolled back for database '${database}'. All migrated records deleted from MongoDB."

        } catch (Exception ex) {
            log.error("Failed to rollback migration for database: {}", database, ex)
            return "FAILED: Failed to rollback migration for database '${database}': ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String startAllDatabasesMigration() {
        authentication.begin()
        try {
            log.info("Starting migration for all databases")

            int batchSize = config.getBatchSize()
            String result = migrationService.migrateAllDatabases(batchSize)

            log.info("Migration completed for all databases")
            return "SUCCESS: ${result}"

        } catch (Exception ex) {
            log.error("Failed to start migration for all databases", ex)
            return "FAILED: Failed to start migration for all databases: ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String getEstimatedTimeRemaining() {
        authentication.begin()
        try {
            List<MigrationStatus> activeMigrations = migrationStatusService.getActiveMigrations()
                    .findAll { it.entityName == ENTITY_NAME }

            if (activeMigrations.isEmpty()) {
                return "No active FolderKeys migrations"
            }

            StringBuilder sb = new StringBuilder()
            sb.append("Estimated Time Remaining\n")
            sb.append("========================\n\n")

            activeMigrations.each { status ->
                long totalRecords = status.totalRecords ?: 0L
                long migratedRecords = status.migratedRecords ?: 0L
                long remainingRecords = totalRecords - migratedRecords

                if (migratedRecords > 0 && status.startTime != null) {
                    long elapsedMillis = System.currentTimeMillis() - status.startTime.time
                    long elapsedHours = TimeUnit.MILLISECONDS.toHours(elapsedMillis)

                    if (elapsedHours > 0) {
                        double recordsPerHour = migratedRecords / (double) elapsedHours
                        double hoursRemaining = remainingRecords / recordsPerHour

                        sb.append("Database: ${status.databaseName}\n")
                        sb.append("  Migrated: ${migratedRecords} / ${totalRecords}\n")
                        sb.append("  Remaining: ${remainingRecords} records\n")
                        sb.append("  Rate: ${String.format('%.0f', recordsPerHour)} records/hour\n")
                        sb.append("  Estimated Time: ${String.format('%.1f', hoursRemaining)} hours\n\n")
                    } else {
                        sb.append("Database: ${status.databaseName}\n")
                        sb.append("  Migration just started, not enough data for estimate\n\n")
                    }
                }
            }

            return sb.toString()

        } catch (Exception ex) {
            log.error("Failed to calculate estimated time remaining", ex)
            return "FAILED: Failed to calculate estimated time: ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String calculateTotalRecords(String database) {
        authentication.begin()
        try {
            if (database == null || database.trim().isEmpty()) {
                return "ERROR: Database name cannot be null or empty"
            }

            log.info("Calculating total records for database: {}", database)

            String result = migrationService.calculateTotalRecords(database)

            log.info("Total records calculation completed for database: {}", database)
            return "SUCCESS: ${result}"

        } catch (Exception ex) {
            log.error("Failed to calculate total records for database: {}", database, ex)
            return "FAILED: Failed to calculate total records for database '${database}': ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    @Override
    String calculateTotalRecordsAllDatabases() {
        authentication.begin()
        try {
            log.info("Calculating total records for all databases")

            String result = migrationService.calculateTotalRecordsAllDatabases()

            log.info("Total records calculation completed for all databases")
            return "SUCCESS: ${result}"

        } catch (Exception ex) {
            log.error("Failed to calculate total records for all databases", ex)
            return "FAILED: Failed to calculate total records for all databases: ${ex.message}"
        } finally {
            authentication.end()
        }
    }

    // Private helper methods

    /**
     * Format migration status as human-readable string.
     */
    private String formatMigrationStatus(MigrationStatus status) {
        StringBuilder sb = new StringBuilder()
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")

        long totalRecords = status.totalRecords ?: 0L
        long migratedRecords = status.migratedRecords ?: 0L
        long failedRecords = status.failedRecords ?: 0L
        double progress = totalRecords > 0 ? (migratedRecords * 100.0 / totalRecords) : 0.0

        sb.append("Migration Progress for Database: ${status.databaseName}\n")
        sb.append("  Status: ${status.status}\n")
        sb.append("  Total: ${totalRecords} records\n")
        sb.append("  Migrated: ${migratedRecords} records\n")
        sb.append("  Failed: ${failedRecords} records\n")
        sb.append("  Progress: ${String.format('%.2f', progress)}%\n")

        if (status.startTime != null) {
            sb.append("  Start Time: ${dateFormat.format(status.startTime)}\n")

            if (status.endTime != null) {
                sb.append("  End Time: ${dateFormat.format(status.endTime)}\n")
                long durationMillis = status.endTime.time - status.startTime.time
                long durationHours = TimeUnit.MILLISECONDS.toHours(durationMillis)
                long durationMinutes = TimeUnit.MILLISECONDS.toMinutes(durationMillis) % 60
                sb.append("  Duration: ${durationHours}h ${durationMinutes}m\n")
            } else {
                long elapsedMillis = System.currentTimeMillis() - status.startTime.time
                long elapsedHours = TimeUnit.MILLISECONDS.toHours(elapsedMillis)
                long elapsedMinutes = TimeUnit.MILLISECONDS.toMinutes(elapsedMillis) % 60
                sb.append("  Elapsed Time: ${elapsedHours}h ${elapsedMinutes}m\n")
            }
        }

        if (status.lastMigratedTimestamp != null) {
            sb.append("  Last Migrated Timestamp: ${status.lastMigratedTimestamp}\n")
        }

        if (status.errorMessage != null && !status.errorMessage.trim().isEmpty()) {
            sb.append("  Error: ${status.errorMessage}\n")
        }

        return sb.toString()
    }
}
