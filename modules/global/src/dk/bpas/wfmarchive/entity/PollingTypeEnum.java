package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.datatypes.impl.EnumClass;

import javax.annotation.Nullable;


public enum PollingTypeEnum implements EnumClass<String> {

    KOFAX("Kofax"),
    WFMTOVENDOR("WfmVendorToSubfolder");

    private String id;

    PollingTypeEnum(String value) {
        this.id = value;
    }

    public String getId() {
        return id;
    }

    @Nullable
    public static PollingTypeEnum fromId(String id) {
        for (PollingTypeEnum at : PollingTypeEnum.values()) {
            if (at.getId().equals(id)) {
                return at;
            }
        }
        return null;
    }
}