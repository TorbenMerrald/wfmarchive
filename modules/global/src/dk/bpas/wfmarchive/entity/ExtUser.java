package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.TenantUser;

import javax.persistence.*;
import java.util.List;

@Entity(name = "wfmarchive_ExtUser")
public class ExtUser extends TenantUser {
    private static final long serialVersionUID = 4933438756446743892L;

    @JoinTable(name = "WFMARCHIVE_EXT_USER_DATABASE_LINK",
            joinColumns = @JoinColumn(name = "EXT_USER_ID"),
            inverseJoinColumns = @JoinColumn(name = "DATABASE_ID"))
    @ManyToMany
    private List<Database> databases;

    @Column(name = "KEYCLOAK_ID")
    private String keycloakId;

    public String getKeycloakId() {
        return keycloakId;
    }

    public void setKeycloakId(String keycloakId) {
        this.keycloakId = keycloakId;
    }

    public List<Database> getDatabases() {
        return databases;
    }

    public void setDatabases(List<Database> databases) {
        this.databases = databases;
    }
}