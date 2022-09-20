package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;


public enum DecimalFormatEnum implements EnumClass<String> {

    KOMMA(","),
    PUNKTUM(".");

    private String id;

    DecimalFormatEnum(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    @Nullable
    public static DecimalFormatEnum fromId(String id) {
        for (DecimalFormatEnum at : DecimalFormatEnum.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}