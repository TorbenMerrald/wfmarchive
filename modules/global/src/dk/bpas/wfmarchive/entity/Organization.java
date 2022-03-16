package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_ORGANIZATION", indexes = {
        @Index(name = "IDX_WFMARCHIVE_ORGANIZATION_UNQ", columnList = "DATABASE_ID, EXTERNALKEY", unique = true)
})
@Entity(name = "wfmarchive_Organization")
public class Organization extends StandardTenantEntity {
    private static final long serialVersionUID = -4937684074033439425L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @NotNull
    @Column(name = "EXTERNALKEY", nullable = false)
    protected String externalkey;

    public String getExternalkey() {
        return externalkey;
    }

    public void setExternalkey(String externalkey) {
        this.externalkey = externalkey;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }
}