package dk.bpas.wfmarchive.config;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

/**
 * Enum defining the write mode for FolderKeys data during migration.
 * Controls where writes are performed during different migration phases.
 */
public enum WriteMode implements EnumClass<String> {

    /**
     * Write only to SQL Server (pre-migration state)
     */
    SQL_ONLY("SQL_ONLY"),

    /**
     * Write to both SQL Server and MongoDB (migration phase)
     */
    DUAL_WRITE("DUAL_WRITE"),

    /**
     * Write only to MongoDB (post-migration state)
     */
    MONGODB_ONLY("MONGODB_ONLY");

    private String id;

    WriteMode(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    public static WriteMode fromId(String id) {
        for (WriteMode mode : WriteMode.values()) {
            if (mode.getId().equals(id)) {
                return mode;
            }
        }
        return null;
    }
}
