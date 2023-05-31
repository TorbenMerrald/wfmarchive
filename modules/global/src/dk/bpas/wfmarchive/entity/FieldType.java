package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;


public enum FieldType implements EnumClass<String> {

    TEXT("String"),
    DATE("date"),
    DOUBLE("Double"),
    AMOUNT("Amount");

    private String id;

    FieldType(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    @Nullable
    public static FieldType fromId(String id) {
        for (FieldType at : FieldType.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}