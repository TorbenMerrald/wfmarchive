package dk.bpas.wfmarchive.service

/**
 * Service interface for migrating FolderKeys data from SQL Server to MongoDB.
 *
 * This service handles the batch migration of 120 million FolderKeys records,
 * with support for resume capability, progress tracking, and data verification.
 *
 * Migration Strategy:
 * - Batch processing: 10,000 records per batch (configurable)
 * - Resume capability: Uses MigrationStatus.lastMigratedTimestamp to resume interrupted migrations
 * - Data transformation: SQL entity to MongoDB document with denormalization
 * - Transaction per batch: Enables resume without re-processing completed batches
 */
public interface FolderKeysMigrationService {
    String NAME = "wfmarchive_FolderKeysMigrationService"

    /**
     * Migrate FolderKeys records for a single database.
     *
     * @param database The database name (archive context) to migrate
     * @param batchSize Number of records to process in each batch
     * @param isResume If true, resume from last migrated timestamp; if false, start from beginning
     * @return Migration status summary message
     */
    String migrateByDatabase(String database, Integer batchSize, Boolean isResume)

    /**
     * Migrate FolderKeys records for all enabled databases.
     *
     * @param batchSize Number of records to process in each batch per database
     * @return Summary of migrations executed
     */
    String migrateAllDatabases(Integer batchSize)

    /**
     * Get the current migration status for a database.
     *
     * @param database The database name to check
     * @return Migration status information or null if no migration found
     */
    Map<String, Object> getMigrationStatus(String database)

    /**
     * Pause an ongoing migration for a database.
     *
     * @param database The database name to pause
     * @return Confirmation message
     */
    String pauseMigration(String database)

    /**
     * Verify data integrity between SQL Server and MongoDB for a database.
     * Compares record counts and samples random records for field equality.
     *
     * @param database The database name to verify
     * @return Verification report with discrepancies (if any)
     */
    Map<String, Object> verifyMigration(String database)

    /**
     * Rollback migration by deleting all migrated records from MongoDB.
     * Does not affect SQL Server data.
     *
     * @param database The database name to rollback
     * @return Confirmation message
     */
    String rollbackMigration(String database)

    /**
     * Calculate and update total record count for a specific database.
     * This is an expensive operation (COUNT with JOINs) and should be run manually via JMX.
     * Updates the MigrationStatus.totalRecords field.
     *
     * @param database The database name to calculate total for
     * @return Confirmation message with count
     */
    String calculateTotalRecords(String database)

    /**
     * Calculate and update total record counts for all databases.
     * This is an expensive operation and should be run manually via JMX during off-peak hours.
     * Updates MigrationStatus.totalRecords field for each database that has a migration.
     *
     * @return Summary message with counts
     */
    String calculateTotalRecordsAllDatabases()
}
