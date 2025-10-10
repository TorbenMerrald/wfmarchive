package dk.bpas.wfmarchive.config;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

/**
 * Enum defining the read source for FolderKeys data during migration.
 * Used to control where the application reads FolderKeys data from.
 */
public enum ReadSource implements EnumClass<String> {

    /**
     * Read from SQL Server database (default, pre-migration state)
     */
    SQL("SQL"),

    /**
     * Read from MongoDB (post-migration state)
     */
    MONGODB("MONGODB");

    private String id;

    ReadSource(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    public static ReadSource fromId(String id) {
        for (ReadSource source : ReadSource.values()) {
            if (source.getId().equals(id)) {
                return source;
            }
        }
        return null;
    }
}
