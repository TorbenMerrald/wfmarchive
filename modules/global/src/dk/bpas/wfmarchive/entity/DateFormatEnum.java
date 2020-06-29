package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;


public enum DateFormatEnum implements EnumClass<String> {

    YYYYMMDD("yyyyMMdd"),
    YYYYMMDD_STREG("yyyy-MM-dd"),
    YYYYMMDD_PUNKTUM("yyyy.MM.dd"),
    DDMMYYYY("ddMMyyyy"),
    DDMMYYYY_STREG("dd-MM-yyyy"),
    DDMMYYYY_PUNKTUM("dd.MM.yyyy"),
    DDMMYY("ddMMyy"),
    DDMMYY_STREG("dd-MM-yy"),
    DDMMYY_PUNKTUM("dd.MM.yy");

    private String id;

    DateFormatEnum(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    @Nullable
    public static DateFormatEnum fromId(String id) {
        for (DateFormatEnum at : DateFormatEnum.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}