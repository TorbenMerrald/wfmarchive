package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;


public enum SortOrderEnum implements EnumClass<String> {

    ASCENDING("A"),
    DESCENDING("D");

    private String id;

    SortOrderEnum(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    @Nullable
    public static SortOrderEnum fromId(String id) {
        for (SortOrderEnum at : SortOrderEnum.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}