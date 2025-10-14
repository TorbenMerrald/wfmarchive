package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import dk.bpas.wfmarchive.entity.MigrationStatus
import dk.bpas.wfmarchive.entity.MigrationStatusEnum
import groovy.util.logging.Slf4j
import org.springframework.stereotype.Service

import javax.inject.Inject

/**
 * Service bean implementation for managing migration status tracking.
 * Provides methods to create, update, and query migration status records.
 */
@Slf4j
@Service(MigrationStatusService.NAME)
class MigrationStatusServiceBean implements MigrationStatusService {

    @Inject
    DataManager dataManager

    @Inject
    Metadata metadata

    @Override
    MigrationStatus createStatus(String databaseName, String entityName, Long totalRecords) {
        log.info("Creating migration status for database: ${databaseName}, entity: ${entityName}, total records: ${totalRecords}")

        // Check if status already exists
        def existingStatus = getStatusByDatabaseAndEntity(databaseName, entityName)
        if (existingStatus != null) {
            log.warn("Migration status already exists for database: ${databaseName}, entity: ${entityName}. Returning existing status.")
            return existingStatus
        }

        def status = metadata.create(MigrationStatus.class)
        status.databaseName = databaseName
        status.entityName = entityName
        status.totalRecords = totalRecords
        status.migratedRecords = 0L
        status.failedRecords = 0L
        status.startTime = new Date()
        status.status = MigrationStatusEnum.RUNNING

        def savedStatus = dataManager.commit(status)
        log.info("Migration status created with ID: ${savedStatus.id}")

        return savedStatus
    }

    @Override
    MigrationStatus updateProgress(UUID statusId, Long migratedRecords, Long failedRecords, Date lastMigratedTimestamp, String lastMigratedId) {
        log.debug("Updating migration progress for status ID: ${statusId}, migrated: ${migratedRecords}, failed: ${failedRecords}")

        def status = getStatus(statusId)
        if (status == null) {
            log.error("Migration status not found with ID: ${statusId}")
            throw new IllegalArgumentException("Migration status not found with ID: ${statusId}")
        }

        status.migratedRecords = migratedRecords
        status.failedRecords = failedRecords
        status.lastMigratedTimestamp = lastMigratedTimestamp
        status.lastMigratedId = lastMigratedId

        def savedStatus = dataManager.commit(status)
        log.debug("Migration progress updated for status ID: ${statusId}")

        return savedStatus
    }

    @Override
    MigrationStatus updateStatus(UUID statusId, MigrationStatusEnum newStatus, String errorMessage) {
        log.info("Updating migration status for ID: ${statusId} to: ${newStatus}")

        def status = getStatus(statusId)
        if (status == null) {
            log.error("Migration status not found with ID: ${statusId}")
            throw new IllegalArgumentException("Migration status not found with ID: ${statusId}")
        }

        status.status = newStatus

        if (errorMessage != null) {
            status.errorMessage = errorMessage
        }

        // Set end time if status is COMPLETED or FAILED
        if (newStatus == MigrationStatusEnum.COMPLETED || newStatus == MigrationStatusEnum.FAILED) {
            status.endTime = new Date()
        }

        def savedStatus = dataManager.commit(status)
        log.info("Migration status updated for ID: ${statusId} to: ${newStatus}")

        return savedStatus
    }

    @Override
    MigrationStatus getStatus(UUID statusId) {
        if (statusId == null) {
            log.warn("Attempted to get status with null ID")
            return null
        }

        return dataManager.load(MigrationStatus.class)
                .id(statusId)
                .optional()
                .orElse(null)
    }

    @Override
    MigrationStatus getStatusByDatabaseAndEntity(String databaseName, String entityName) {
        if (databaseName == null || entityName == null) {
            log.warn("Attempted to get status with null databaseName or entityName")
            return null
        }

        def results = dataManager.load(MigrationStatus.class)
                .query("select e from wfmarchive_MigrationStatus e where e.databaseName = :databaseName and e.entityName = :entityName order by e.createTs desc")
                .parameter("databaseName", databaseName)
                .parameter("entityName", entityName)
                .list()

        return results.isEmpty() ? null : results.get(0)
    }

    @Override
    List<MigrationStatus> getActiveMigrations() {
        return dataManager.load(MigrationStatus.class)
                .query("select e from wfmarchive_MigrationStatus e where e.status in :statuses order by e.startTime desc")
                .parameter("statuses", [MigrationStatusEnum.RUNNING.getId(), MigrationStatusEnum.PAUSED.getId()])
                .list()
    }

    @Override
    List<MigrationStatus> getMigrationsByDatabase(String databaseName) {
        if (databaseName == null) {
            log.warn("Attempted to get migrations with null databaseName")
            return []
        }

        return dataManager.load(MigrationStatus.class)
                .query("select e from wfmarchive_MigrationStatus e where e.databaseName = :databaseName order by e.createTs desc")
                .parameter("databaseName", databaseName)
                .list()
    }

    @Override
    List<MigrationStatus> getMigrationsByEntity(String entityName) {
        if (entityName == null) {
            log.warn("Attempted to get migrations with null entityName")
            return []
        }

        return dataManager.load(MigrationStatus.class)
                .query("select e from wfmarchive_MigrationStatus e where e.entityName = :entityName order by e.createTs desc")
                .parameter("entityName", entityName)
                .list()
    }

    @Override
    MigrationStatus completeMigration(UUID statusId) {
        log.info("Completing migration for status ID: ${statusId}")
        return updateStatus(statusId, MigrationStatusEnum.COMPLETED, null)
    }

    @Override
    MigrationStatus failMigration(UUID statusId, String errorMessage) {
        log.error("Failing migration for status ID: ${statusId}, error: ${errorMessage}")
        return updateStatus(statusId, MigrationStatusEnum.FAILED, errorMessage)
    }

    @Override
    MigrationStatus pauseMigration(UUID statusId) {
        log.info("Pausing migration for status ID: ${statusId}")
        return updateStatus(statusId, MigrationStatusEnum.PAUSED, null)
    }

    @Override
    MigrationStatus resumeMigration(UUID statusId) {
        log.info("Resuming migration for status ID: ${statusId}")
        return updateStatus(statusId, MigrationStatusEnum.RUNNING, null)
    }
}
