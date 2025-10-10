package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;

/**
 * Enum representing the various states of a data migration process.
 */
public enum MigrationStatusEnum implements EnumClass<String> {

    RUNNING("RUNNING"),
    PAUSED("PAUSED"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED");

    private String id;

    MigrationStatusEnum(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    @Nullable
    public static MigrationStatusEnum fromId(String id) {
        for (MigrationStatusEnum at : MigrationStatusEnum.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}
