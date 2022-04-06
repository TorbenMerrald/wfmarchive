package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.cuba.security.entity.Role;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_DATABASE_ACCESS_ROLE", indexes = {
        @Index(name = "IDX_WFMARCHIVE_DATABASE_ACCESS_ROLE", columnList = "TENANT_ID, DATABASE_ID, ROLE_ID")
})
@Entity(name = "wfmarchive_DatabaseAccessRole")
public class DatabaseAccessRole extends StandardTenantEntity {
    private static final long serialVersionUID = 3587164896474559109L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    private Database database;

    @JoinColumn(name = "ROLE_ID")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @NotNull
    private Role role;

    public void setRole(Role role) {
        this.role = role;
    }

    public Role getRole() {
        return role;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

}