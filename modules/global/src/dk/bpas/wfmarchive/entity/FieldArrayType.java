package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;


public enum FieldArrayType implements EnumClass<String> {

    SEMICOLON("S"),
    COMMA("C");

    private String id;

    FieldArrayType(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    @Nullable
    public static FieldArrayType fromId(String id) {
        for (FieldArrayType at : FieldArrayType.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}