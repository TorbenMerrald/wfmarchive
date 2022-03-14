package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_WORKFLOWS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_WORKFLOWS_UNQ", columnList = "DATABASE_ID, NAME", unique = true)
})
@Entity(name = "wfmarchive_Workflows")
@NamePattern("%s|name")
public class Workflows extends StandardTenantEntity {
    private static final long serialVersionUID = -2893510920309250811L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    private Database database;

    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @Column(name = "DESCRIPTION")
    private String description;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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