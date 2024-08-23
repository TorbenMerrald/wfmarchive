package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;


public enum DeletionTypeEnum implements EnumClass<Integer> {

    UNPROCESSED(0),
    DELETE(10),
    ISDELETED(20),
    DONOTDELETE(30),
    ERROR(90);

    private Integer id;

    DeletionTypeEnum(Integer value) {
        this.id = value;
    }

    public Integer getId() {
        return id;
    }

    @Nullable
    public static DeletionTypeEnum fromId(Integer id) {
        for (DeletionTypeEnum at : DeletionTypeEnum.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}