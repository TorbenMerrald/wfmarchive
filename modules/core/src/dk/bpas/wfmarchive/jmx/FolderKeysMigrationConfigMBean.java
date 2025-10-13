package dk.bpas.wfmarchive.jmx;

import com.haulmont.cuba.core.sys.jmx.JmxBean;
import org.springframework.jmx.export.annotation.ManagedAttribute;
import org.springframework.jmx.export.annotation.ManagedOperation;
import org.springframework.jmx.export.annotation.ManagedResource;

/**
 * JMX MBean interface for FolderKeys migration configuration.
 * Allows runtime configuration changes without application restart.
 */
@JmxBean(module = "wfmarchive", alias = "FolderKeysMigrationConfig")
@ManagedResource(description = "FolderKeys MongoDB Migration Configuration")
public interface FolderKeysMigrationConfigMBean {

    /**
     * Get current enabled status.
     * @return true if migration is enabled
     */
    @ManagedAttribute(description = "Enable or disable migration execution")
    boolean getEnabled();

    /**
     * Set migration enabled status.
     * @param enabled true to enable migration
     */
    @ManagedAttribute(description = "Enable or disable migration execution")
    void setEnabled(boolean enabled);

    /**
     * Get current read source.
     * @return the read source (SQL or MONGODB)
     */
    @ManagedAttribute(description = "Read source for FolderKeys data (SQL or MONGODB)")
    String getReadSource();

    /**
     * Set read source.
     * @param source the read source (SQL or MONGODB)
     */
    @ManagedAttribute(description = "Read source for FolderKeys data (SQL or MONGODB)")
    void setReadSource(String source);

    /**
     * Get current write mode.
     * @return the write mode (SQL_ONLY, DUAL_WRITE, or MONGODB_ONLY)
     */
    @ManagedAttribute(description = "Write mode (SQL_ONLY, DUAL_WRITE, MONGODB_ONLY)")
    String getWriteMode();

    /**
     * Set write mode.
     * @param mode the write mode (SQL_ONLY, DUAL_WRITE, or MONGODB_ONLY)
     */
    @ManagedAttribute(description = "Write mode (SQL_ONLY, DUAL_WRITE, MONGODB_ONLY)")
    void setWriteMode(String mode);

    /**
     * Get current batch size.
     * @return the batch size
     */
    @ManagedAttribute(description = "Number of records per batch")
    int getBatchSize();

    /**
     * Set batch size.
     * @param batchSize the batch size (must be > 0)
     */
    @ManagedAttribute(description = "Number of records per batch")
    void setBatchSize(int batchSize);

    /**
     * Get maximum records per run.
     * @return the maximum records per run (0 or negative = unlimited)
     */
    @ManagedAttribute(description = "Maximum records to migrate in a single run (0 = unlimited)")
    int getMaxRecordsPerRun();

    /**
     * Set maximum records per run.
     * @param maxRecords the maximum records (0 or negative for unlimited)
     */
    @ManagedAttribute(description = "Maximum records to migrate in a single run (0 = unlimited)")
    void setMaxRecordsPerRun(int maxRecords);

    /**
     * Get migration start hour.
     * @return the start hour (0-23)
     */
    @ManagedAttribute(description = "Migration window start hour (0-23)")
    int getStartHour();

    /**
     * Set migration start hour.
     * @param hour the start hour (0-23)
     */
    @ManagedAttribute(description = "Migration window start hour (0-23)")
    void setStartHour(int hour);

    /**
     * Get migration end hour.
     * @return the end hour (0-23)
     */
    @ManagedAttribute(description = "Migration window end hour (0-23)")
    int getEndHour();

    /**
     * Set migration end hour.
     * @param hour the end hour (0-23)
     */
    @ManagedAttribute(description = "Migration window end hour (0-23)")
    void setEndHour(int hour);

    /**
     * Get pause on error setting.
     * @return true if migration pauses on error
     */
    @ManagedAttribute(description = "Pause migration on error")
    boolean getPauseOnError();

    /**
     * Set pause on error.
     * @param pause true to pause on error
     */
    @ManagedAttribute(description = "Pause migration on error")
    void setPauseOnError(boolean pause);

    /**
     * Get verify after batch setting.
     * @return true if verification runs after each batch
     */
    @ManagedAttribute(description = "Verify data after each batch")
    boolean getVerifyAfterBatch();

    /**
     * Set verify after batch.
     * @param verify true to verify after each batch
     */
    @ManagedAttribute(description = "Verify data after each batch")
    void setVerifyAfterBatch(boolean verify);

    /**
     * Get current configuration as formatted string.
     * @return formatted configuration summary
     */
    @ManagedOperation(description = "Get current configuration summary")
    String getConfigurationSummary();

    /**
     * Reload configuration from app.properties.
     * @return status message
     */
    @ManagedOperation(description = "Reload configuration from app.properties")
    String reloadConfiguration();

    /**
     * Switch to SQL read mode (for rollback scenarios).
     * @return status message
     */
    @ManagedOperation(description = "Switch to SQL read mode")
    String switchToSqlReadMode();

    /**
     * Switch to MongoDB read mode (for cutover).
     * @return status message
     */
    @ManagedOperation(description = "Switch to MongoDB read mode")
    String switchToMongoDbReadMode();

    /**
     * Enable dual-write mode (write to both SQL and MongoDB).
     * @return status message
     */
    @ManagedOperation(description = "Enable dual-write mode")
    String enableDualWrite();

    /**
     * Switch to MongoDB-only write mode (final cutover).
     * @return status message
     */
    @ManagedOperation(description = "Switch to MongoDB-only write mode")
    String switchToMongoDbOnlyWrite();
}
