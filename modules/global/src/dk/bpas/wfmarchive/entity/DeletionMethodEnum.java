package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;


public enum DeletionMethodEnum implements EnumClass<String> {

    DB2TABLE("DB2"),
    INTERNALTABLE("MSSQL"),
    DIRECTLY("DIRECTLY");

    private String id;

    DeletionMethodEnum(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    @Nullable
    public static DeletionMethodEnum fromId(String id) {
        for (DeletionMethodEnum at : DeletionMethodEnum.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}