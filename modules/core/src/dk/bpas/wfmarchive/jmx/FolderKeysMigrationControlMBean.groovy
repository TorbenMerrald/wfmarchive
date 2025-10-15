package dk.bpas.wfmarchive.jmx

import com.haulmont.cuba.core.sys.jmx.JmxBean
import org.springframework.jmx.export.annotation.ManagedOperation
import org.springframework.jmx.export.annotation.ManagedOperationParameter
import org.springframework.jmx.export.annotation.ManagedOperationParameters
import org.springframework.jmx.export.annotation.ManagedResource

/**
 * JMX MBean interface for manual control of FolderKeys migration.
 * Provides operations for starting, stopping, pausing, resuming, and monitoring migrations.
 *
 * Access via JMX console:
 * - Domain: wfmarchive
 * - Bean: folderKeysMigrationControl
 */
@JmxBean(module = "wfmarchive", alias = "folderKeysMigrationControl")
@ManagedResource(description = "JMX bean for manual FolderKeys migration control and monitoring")
interface FolderKeysMigrationControlMBean {

    /**
     * Start migration for a specific database.
     *
     * @param database The name of the database to migrate
     * @param batchSize Number of records to process per batch (default: 10000)
     * @return Status message indicating success or failure
     */
    @ManagedOperation(description = "Start migration for a specific database")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name to migrate"),
            @ManagedOperationParameter(name = "batchSize", description = "Records per batch (default: 10000)")
    ])
    String startMigration(String database, int batchSize)

    /**
     * Start migration for a specific database with default batch size.
     *
     * @param database The name of the database to migrate
     * @return Status message indicating success or failure
     */
    @ManagedOperation(description = "Start migration for a specific database (default batch size)")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name to migrate")
    ])
    String startMigration(String database)

    /**
     * Stop migration for a specific database.
     * Marks the migration as FAILED to prevent automatic resume.
     *
     * @param database The name of the database
     * @return Status message indicating success or failure
     */
    @ManagedOperation(description = "Stop migration for a specific database")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name")
    ])
    String stopMigration(String database)

    /**
     * Pause migration for a specific database.
     * Migration can be resumed later from where it left off.
     *
     * @param database The name of the database
     * @return Status message indicating success or failure
     */
    @ManagedOperation(description = "Pause migration for a specific database")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name")
    ])
    String pauseMigration(String database)

    /**
     * Resume paused migration for a specific database.
     * Continues from the last successfully migrated record.
     *
     * @param database The name of the database
     * @return Status message indicating success or failure
     */
    @ManagedOperation(description = "Resume paused migration for a specific database")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name")
    ])
    String resumeMigration(String database)

    /**
     * Get migration progress for a specific database.
     * Returns detailed progress information including percentage complete,
     * records migrated, failed records, and estimated time remaining.
     *
     * @param database The name of the database
     * @return Progress report as formatted string
     */
    @ManagedOperation(description = "Get migration progress for a specific database")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name")
    ])
    String getMigrationProgress(String database)

    /**
     * Get status of all FolderKeys migrations across all databases.
     * Returns summary of all migrations with their current status and progress.
     *
     * @return Status report for all migrations as formatted string
     */
    @ManagedOperation(description = "Get status of all FolderKeys migrations")
    String getAllMigrationsStatus()

    /**
     * Verify migration data consistency for a specific database.
     * Compares record counts and samples random records for field equality.
     *
     * @param database The name of the database
     * @return Verification report as formatted string
     */
    @ManagedOperation(description = "Verify migration data consistency")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name")
    ])
    String verifyMigration(String database)

    /**
     * Rollback migration for a specific database.
     * Deletes all migrated records from MongoDB and marks migration as FAILED.
     * SQL Server data remains unchanged.
     *
     * WARNING: This operation cannot be undone.
     *
     * @param database The name of the database
     * @return Status message indicating success or failure
     */
    @ManagedOperation(description = "Rollback migration (WARNING: Cannot be undone)")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name")
    ])
    String rollbackMigration(String database)

    /**
     * Start migration for all databases with default batch size.
     * Initiates batch migration across all configured databases.
     *
     * @return Status message indicating success or failure
     */
    @ManagedOperation(description = "Start migration for all databases")
    String startAllDatabasesMigration()

    /**
     * Get estimated time remaining for all active migrations.
     * Calculates based on current migration rate.
     *
     * @return Time estimate report as formatted string
     */
    @ManagedOperation(description = "Get estimated time remaining for all migrations")
    String getEstimatedTimeRemaining()

    /**
     * Calculate and update total record count for a specific database.
     * This is an expensive operation (COUNT with JOINs) - run manually during off-peak hours.
     * Updates the MigrationStatus.totalRecords field.
     *
     * @param database The name of the database
     * @return Status message with calculated count
     */
    @ManagedOperation(description = "Calculate and update total records count for a database (expensive operation)")
    @ManagedOperationParameters([
            @ManagedOperationParameter(name = "database", description = "Database name")
    ])
    String calculateTotalRecords(String database)

    /**
     * Calculate and update total record counts for all databases.
     * This is an expensive operation - run manually during off-peak hours.
     * Updates MigrationStatus.totalRecords for each database that has a migration.
     *
     * @return Summary message with counts
     */
    @ManagedOperation(description = "Calculate and update total records for all databases (expensive operation)")
    String calculateTotalRecordsAllDatabases()
}
