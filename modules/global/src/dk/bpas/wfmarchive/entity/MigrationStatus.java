package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.UUID;

/**
 * Entity for tracking migration status during FolderKeys MongoDB migration.
 * Enables resume capability and progress monitoring.
 */
@Table(name = "WFMARCHIVE_MIGRATION_STATUS", indexes = {
        @Index(name = "IDX_MIGRATION_STATUS_DB_ENTITY", columnList = "DATABASE_NAME, ENTITY_NAME"),
        @Index(name = "IDX_MIGRATION_STATUS_STATUS", columnList = "STATUS")
})
@Entity(name = "wfmarchive_MigrationStatus")
@NamePattern("%s|databaseName")
public class MigrationStatus extends StandardEntity {
    private static final long serialVersionUID = -4567890123456789012L;

    @NotNull
    @Column(name = "DATABASE_NAME", nullable = false)
    private String databaseName;

    @NotNull
    @Column(name = "ENTITY_NAME", nullable = false, length = 100)
    private String entityName;

    @Column(name = "TOTAL_RECORDS")
    private Long totalRecords;

    @Column(name = "MIGRATED_RECORDS")
    private Long migratedRecords;

    @Column(name = "FAILED_RECORDS")
    private Long failedRecords;

    @Column(name = "LAST_MIGRATED_ID")
    private UUID lastMigratedId;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "LAST_MIGRATED_TIMESTAMP")
    private Date lastMigratedTimestamp;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "START_TIME")
    private Date startTime;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "END_TIME")
    private Date endTime;

    @NotNull
    @Column(name = "STATUS", nullable = false, length = 50)
    private String status;

    @Lob
    @Column(name = "ERROR_MESSAGE")
    private String errorMessage;

    public MigrationStatusEnum getStatus() {
        return status == null ? null : MigrationStatusEnum.fromId(status);
    }

    public void setStatus(MigrationStatusEnum status) {
        this.status = status == null ? null : status.getId();
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Date getEndTime() {
        return endTime;
    }

    public void setEndTime(Date endTime) {
        this.endTime = endTime;
    }

    public Date getStartTime() {
        return startTime;
    }

    public void setStartTime(Date startTime) {
        this.startTime = startTime;
    }

    public UUID getLastMigratedId() {
        return lastMigratedId;
    }

    public void setLastMigratedId(UUID lastMigratedId) {
        this.lastMigratedId = lastMigratedId;
    }

    public Date getLastMigratedTimestamp() {
        return lastMigratedTimestamp;
    }

    public void setLastMigratedTimestamp(Date lastMigratedTimestamp) {
        this.lastMigratedTimestamp = lastMigratedTimestamp;
    }

    public Long getFailedRecords() {
        return failedRecords;
    }

    public void setFailedRecords(Long failedRecords) {
        this.failedRecords = failedRecords;
    }

    public Long getMigratedRecords() {
        return migratedRecords;
    }

    public void setMigratedRecords(Long migratedRecords) {
        this.migratedRecords = migratedRecords;
    }

    public Long getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(Long totalRecords) {
        this.totalRecords = totalRecords;
    }

    public String getEntityName() {
        return entityName;
    }

    public void setEntityName(String entityName) {
        this.entityName = entityName;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public void setDatabaseName(String databaseName) {
        this.databaseName = databaseName;
    }

    /**
     * Calculate migration progress percentage.
     *
     * @return Progress percentage (0-100) or 0 if total records is null or zero
     */
    public double getProgressPercentage() {
        if (totalRecords == null || totalRecords == 0) {
            return 0.0;
        }
        if (migratedRecords == null) {
            return 0.0;
        }
        return (migratedRecords.doubleValue() / totalRecords.doubleValue()) * 100.0;
    }

    /**
     * Check if migration is complete.
     *
     * @return true if status is COMPLETED
     */
    public boolean isComplete() {
        return MigrationStatusEnum.COMPLETED.equals(getStatus());
    }

    /**
     * Check if migration is running.
     *
     * @return true if status is RUNNING
     */
    public boolean isRunning() {
        return MigrationStatusEnum.RUNNING.equals(getStatus());
    }

    /**
     * Check if migration has failed.
     *
     * @return true if status is FAILED
     */
    public boolean isFailed() {
        return MigrationStatusEnum.FAILED.equals(getStatus());
    }

    /**
     * Check if migration is paused.
     *
     * @return true if status is PAUSED
     */
    public boolean isPaused() {
        return MigrationStatusEnum.PAUSED.equals(getStatus());
    }
}
