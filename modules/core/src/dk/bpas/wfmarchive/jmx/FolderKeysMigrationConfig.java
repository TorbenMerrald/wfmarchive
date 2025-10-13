package dk.bpas.wfmarchive.jmx;

import dk.bpas.wfmarchive.config.ReadSource;
import dk.bpas.wfmarchive.config.WriteMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.inject.Inject;

/**
 * JMX MBean implementation for FolderKeys migration configuration.
 * Provides runtime control over migration settings via JMX console.
 */
@Component("wfmarchive_FolderKeysMigrationConfig")
public class FolderKeysMigrationConfig implements FolderKeysMigrationConfigMBean {

    private static final Logger log = LoggerFactory.getLogger(FolderKeysMigrationConfig.class);

    @Inject
    private dk.bpas.wfmarchive.config.FolderKeysMigrationConfig config;

    @Override
    public boolean getEnabled() {
        return config.getEnabled();
    }

    @Override
    public void setEnabled(boolean enabled) {
        log.info("Setting migration enabled to: {}", enabled);
        config.setEnabled(enabled);
    }

    @Override
    public String getReadSource() {
        return config.getReadSource().getId();
    }

    @Override
    public void setReadSource(String source) {
        validateReadSource(source);
        log.info("Setting read source to: {}", source);
        config.setReadSource(ReadSource.fromId(source));
    }

    @Override
    public String getWriteMode() {
        return config.getWriteMode().getId();
    }

    @Override
    public void setWriteMode(String mode) {
        validateWriteMode(mode);
        log.info("Setting write mode to: {}", mode);
        config.setWriteMode(WriteMode.fromId(mode));
    }

    @Override
    public int getBatchSize() {
        return config.getBatchSize();
    }

    @Override
    public void setBatchSize(int batchSize) {
        validateBatchSize(batchSize);
        log.info("Setting batch size to: {}", batchSize);
        config.setBatchSize(batchSize);
    }

    @Override
    public int getMaxRecordsPerRun() {
        return config.getMaxRecordsPerRun();
    }

    @Override
    public void setMaxRecordsPerRun(int maxRecords) {
        log.info("Setting max records per run to: {} (0 = unlimited)", maxRecords);
        config.setMaxRecordsPerRun(maxRecords);
    }

    @Override
    public int getStartHour() {
        return config.getStartHour();
    }

    @Override
    public void setStartHour(int hour) {
        validateHour(hour, "startHour");
        log.info("Setting start hour to: {}", hour);
        config.setStartHour(hour);
    }

    @Override
    public int getEndHour() {
        return config.getEndHour();
    }

    @Override
    public void setEndHour(int hour) {
        validateHour(hour, "endHour");
        log.info("Setting end hour to: {}", hour);
        config.setEndHour(hour);
    }

    @Override
    public boolean getPauseOnError() {
        return config.getPauseOnError();
    }

    @Override
    public void setPauseOnError(boolean pause) {
        log.info("Setting pause on error to: {}", pause);
        config.setPauseOnError(pause);
    }

    @Override
    public boolean getVerifyAfterBatch() {
        return config.getVerifyAfterBatch();
    }

    @Override
    public void setVerifyAfterBatch(boolean verify) {
        log.info("Setting verify after batch to: {}", verify);
        config.setVerifyAfterBatch(verify);
    }

    @Override
    public String getConfigurationSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("FolderKeys Migration Configuration:\n");
        sb.append("===================================\n");
        sb.append("Enabled: ").append(getEnabled()).append("\n");
        sb.append("Read Source: ").append(getReadSource()).append("\n");
        sb.append("Write Mode: ").append(getWriteMode()).append("\n");
        sb.append("Batch Size: ").append(getBatchSize()).append("\n");
        int maxRecords = getMaxRecordsPerRun();
        sb.append("Max Records Per Run: ").append(maxRecords > 0 ? maxRecords : "Unlimited").append("\n");
        sb.append("Execution Window: ").append(getStartHour()).append(":00 - ").append(getEndHour()).append(":00\n");
        sb.append("Pause On Error: ").append(getPauseOnError()).append("\n");
        sb.append("Verify After Batch: ").append(getVerifyAfterBatch()).append("\n");
        return sb.toString();
    }

    @Override
    public String reloadConfiguration() {
        try {
            log.info("Reloading configuration from database");
            // CUBA Config interface automatically reloads from database (SYS_CONFIG table)
            return "Configuration reloaded successfully from database. Current settings:\n" + getConfigurationSummary();
        } catch (Exception e) {
            log.error("Failed to reload configuration", e);
            return "Failed to reload configuration: " + e.getMessage();
        }
    }

    @Override
    public String switchToSqlReadMode() {
        try {
            log.info("Switching to SQL read mode");
            setReadSource("SQL");
            return "Successfully switched to SQL read mode";
        } catch (Exception e) {
            log.error("Failed to switch to SQL read mode", e);
            return "Failed to switch to SQL read mode: " + e.getMessage();
        }
    }

    @Override
    public String switchToMongoDbReadMode() {
        try {
            log.info("Switching to MongoDB read mode");
            setReadSource("MONGODB");
            return "Successfully switched to MongoDB read mode";
        } catch (Exception e) {
            log.error("Failed to switch to MongoDB read mode", e);
            return "Failed to switch to MongoDB read mode: " + e.getMessage();
        }
    }

    @Override
    public String enableDualWrite() {
        try {
            log.info("Enabling dual-write mode");
            setWriteMode("DUAL_WRITE");
            return "Successfully enabled dual-write mode (writes to both SQL and MongoDB)";
        } catch (Exception e) {
            log.error("Failed to enable dual-write mode", e);
            return "Failed to enable dual-write mode: " + e.getMessage();
        }
    }

    @Override
    public String switchToMongoDbOnlyWrite() {
        try {
            log.info("Switching to MongoDB-only write mode");
            setWriteMode("MONGODB_ONLY");
            return "Successfully switched to MongoDB-only write mode";
        } catch (Exception e) {
            log.error("Failed to switch to MongoDB-only write mode", e);
            return "Failed to switch to MongoDB-only write mode: " + e.getMessage();
        }
    }

    // Validation methods

    private void validateReadSource(String source) {
        ReadSource readSource = ReadSource.fromId(source);
        if (readSource == null) {
            throw new IllegalArgumentException(
                "Invalid read source: " + source + ". Must be SQL or MONGODB"
            );
        }
    }

    private void validateWriteMode(String mode) {
        WriteMode writeMode = WriteMode.fromId(mode);
        if (writeMode == null) {
            throw new IllegalArgumentException(
                "Invalid write mode: " + mode + ". Must be SQL_ONLY, DUAL_WRITE, or MONGODB_ONLY"
            );
        }
    }

    private void validateBatchSize(int batchSize) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                "Batch size must be greater than 0, got: " + batchSize
            );
        }
        if (batchSize > 100000) {
            log.warn("Batch size {} is very large, may cause memory issues", batchSize);
        }
    }

    private void validateHour(int hour, String fieldName) {
        if (hour < 0 || hour > 23) {
            throw new IllegalArgumentException(
                fieldName + " must be between 0 and 23, got: " + hour
            );
        }
    }
}
