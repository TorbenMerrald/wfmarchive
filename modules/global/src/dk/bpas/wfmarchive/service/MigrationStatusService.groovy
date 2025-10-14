package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.MigrationStatus
import dk.bpas.wfmarchive.entity.MigrationStatusEnum

/**
 * Service interface for managing migration status tracking.
 * Provides methods to create, update, and query migration status records.
 */
public interface MigrationStatusService {
    String NAME = "wfmarchive_MigrationStatusService"

    /**
     * Create a new migration status record.
     *
     * @param databaseName The name of the database being migrated
     * @param entityName The name of the entity being migrated
     * @param totalRecords The total number of records to migrate
     * @return The created MigrationStatus entity
     */
    MigrationStatus createStatus(String databaseName, String entityName, Long totalRecords)

    /**
     * Update migration progress.
     *
     * @param statusId The ID of the migration status to update
     * @param migratedRecords Number of successfully migrated records
     * @param failedRecords Number of failed records
     * @param lastMigratedTimestamp Timestamp of the last successfully migrated record (for timestamp-based pagination)
     * @param lastMigratedId ID of the last successfully migrated record (for compound pagination with timestamp)
     * @return The updated MigrationStatus entity
     */
    MigrationStatus updateProgress(UUID statusId, Long migratedRecords, Long failedRecords, Date lastMigratedTimestamp, String lastMigratedId)

    /**
     * Update migration status.
     *
     * @param statusId The ID of the migration status to update
     * @param status The new status
     * @param errorMessage Optional error message (for FAILED status)
     * @return The updated MigrationStatus entity
     */
    MigrationStatus updateStatus(UUID statusId, MigrationStatusEnum status, String errorMessage)

    /**
     * Get migration status by ID.
     *
     * @param statusId The ID of the migration status
     * @return The MigrationStatus entity or null if not found
     */
    MigrationStatus getStatus(UUID statusId)

    /**
     * Get migration status by database and entity name.
     *
     * @param databaseName The name of the database
     * @param entityName The name of the entity
     * @return The MigrationStatus entity or null if not found
     */
    MigrationStatus getStatusByDatabaseAndEntity(String databaseName, String entityName)

    /**
     * Get all active migrations (RUNNING or PAUSED status).
     *
     * @return List of active MigrationStatus entities
     */
    List<MigrationStatus> getActiveMigrations()

    /**
     * Get all migrations for a specific database.
     *
     * @param databaseName The name of the database
     * @return List of MigrationStatus entities for the database
     */
    List<MigrationStatus> getMigrationsByDatabase(String databaseName)

    /**
     * Get all migrations for a specific entity name.
     *
     * @param entityName The name of the entity
     * @return List of MigrationStatus entities for the entity
     */
    List<MigrationStatus> getMigrationsByEntity(String entityName)

    /**
     * Mark migration as complete.
     *
     * @param statusId The ID of the migration status
     * @return The updated MigrationStatus entity
     */
    MigrationStatus completeMigration(UUID statusId)

    /**
     * Mark migration as failed.
     *
     * @param statusId The ID of the migration status
     * @param errorMessage The error message
     * @return The updated MigrationStatus entity
     */
    MigrationStatus failMigration(UUID statusId, String errorMessage)

    /**
     * Pause migration.
     *
     * @param statusId The ID of the migration status
     * @return The updated MigrationStatus entity
     */
    MigrationStatus pauseMigration(UUID statusId)

    /**
     * Resume migration.
     *
     * @param statusId The ID of the migration status
     * @return The updated MigrationStatus entity
     */
    MigrationStatus resumeMigration(UUID statusId)
}
