package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_FOLDER_POLLING", indexes = {
        @Index(name = "IDX_WFMARCHIVE_FOLDER_POLLING", columnList = "TENANT_ID, DATABASE_ID, NAME")
})
@Entity(name = "wfmarchive_FolderPolling")
public class FolderPolling extends StandardTenantEntity {
    private static final long serialVersionUID = 1314079490588589362L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @Column(name = "NAME")
    protected String name;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MAPPING_ID")
    protected Mapping mapping;

    @NotNull
    @Column(name = "ENABLED", nullable = false)
    protected Boolean enabled = false;

    @NotNull
    @Column(name = "FROM_FOLDER", nullable = false)
    protected String fromFolder;

    public Mapping getMapping() {
        return mapping;
    }

    public void setMapping(Mapping mapping) {
        this.mapping = mapping;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFromFolder() {
        return fromFolder;
    }

    public void setFromFolder(String fromFolder) {
        this.fromFolder = fromFolder;
    }
}