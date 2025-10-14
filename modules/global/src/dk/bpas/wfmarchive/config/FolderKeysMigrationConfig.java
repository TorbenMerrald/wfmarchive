package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;
import com.haulmont.cuba.core.config.defaults.DefaultBoolean;
import com.haulmont.cuba.core.config.defaults.DefaultInt;

/**
 * Configuration interface for FolderKeys MongoDB migration.
 * Controls migration behavior, read/write modes, and execution parameters.
 *
 * Configuration properties are stored in the database (SYS_CONFIG table) and can be
 * dynamically updated via JMX. Changes persist across application restarts.
 *
 * Initial values can be set in app.properties and will be copied to database on first use.
 */
@Source(type = SourceType.DATABASE)
public interface FolderKeysMigrationConfig extends Config {

    /**
     * Enable or disable the migration process.
     * When false, scheduled migration tasks will not execute.
     *
     * @return true if migration is enabled, false otherwise
     */
    @Property("wfmarchive.migration.folderkeys.enabled")
    @DefaultBoolean(false)
    Boolean getEnabled();
    void setEnabled(Boolean enabled);

    /**
     * Determines the source for read operations (SQL Server or MongoDB).
     * Controls where the application reads FolderKeys data from.
     *
     * @return the read source (SQL or MONGODB)
     */
    @Property("wfmarchive.migration.folderkeys.readSource")
    @Default("SQL")
    ReadSource getReadSource();
    void setReadSource(ReadSource source);

    /**
     * Determines the write mode (SQL only, dual-write, or MongoDB only).
     * Controls where writes are performed during different migration phases.
     *
     * @return the write mode (SQL_ONLY, DUAL_WRITE, or MONGODB_ONLY)
     */
    @Property("wfmarchive.migration.folderkeys.writeMode")
    @Default("SQL_ONLY")
    WriteMode getWriteMode();
    void setWriteMode(WriteMode mode);

    /**
     * Number of records to process in each batch during migration.
     * Larger batches are more efficient but require more memory.
     *
     * @return the batch size (default: 50000)
     */
    @Property("wfmarchive.migration.folderkeys.batchSize")
    @DefaultInt(50000)
    Integer getBatchSize();
    void setBatchSize(Integer batchSize);

    /**
     * Maximum number of records to migrate in a single migration run.
     * Migration will stop after processing this many records and can be resumed later.
     * Set to 0 or negative for unlimited (migrate all records).
     *
     * @return the maximum records per run (default: 500000)
     */
    @Property("wfmarchive.migration.folderkeys.maxRecordsPerRun")
    @DefaultInt(500000)
    Integer getMaxRecordsPerRun();
    void setMaxRecordsPerRun(Integer maxRecords);

    /**
     * Hour of day (0-23) when migration execution window starts.
     * Migration only runs during nighttime hours to avoid impacting production.
     *
     * @return the start hour (default: 22, which is 10 PM)
     */
    @Property("wfmarchive.migration.folderkeys.startHour")
    @DefaultInt(22)
    Integer getStartHour();
    void setStartHour(Integer hour);

    /**
     * Hour of day (0-23) when migration execution window ends.
     * Migration pauses when this hour is reached.
     *
     * @return the end hour (default: 6, which is 6 AM)
     */
    @Property("wfmarchive.migration.folderkeys.endHour")
    @DefaultInt(6)
    Integer getEndHour();
    void setEndHour(Integer hour);

    /**
     * Whether to pause migration execution when an error occurs.
     * If true, migration stops on first error for manual intervention.
     * If false, errors are logged and migration continues.
     *
     * @return true to pause on error, false to continue
     */
    @Property("wfmarchive.migration.folderkeys.pauseOnError")
    @DefaultBoolean(true)
    Boolean getPauseOnError();
    void setPauseOnError(Boolean pause);

    /**
     * Whether to verify data integrity after each batch.
     * Enables detailed verification but may slow down migration.
     *
     * @return true to verify after each batch, false otherwise
     */
    @Property("wfmarchive.migration.folderkeys.verifyAfterBatch")
    @DefaultBoolean(false)
    Boolean getVerifyAfterBatch();
    void setVerifyAfterBatch(Boolean verify);
}
