package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.core.TenantId;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.*;

import javax.persistence.Entity;
import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.Date;

@NamePattern("%s|key")
@Table(name = "WFMARCHIVE_FOLDER_KEYS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_FOLDER_KEYS_UNQ", columnList = "TENANT_ID, FOLDERTYPE_ID, ORGANIZATION_ID, KEY_", unique = true),
        @Index(name = "IDX_WFMARCHIVE_FOLDER_KEYS_MIGRATE", columnList = "CREATE_TS, ID"),
        @Index(name = "IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE", columnList = "ID, VERSION, DESCRIPTION, UPDATE_TS, UPDATED_BY")
})
@Entity(name = "wfmarchive_FolderKeys")
public class FolderKeys extends BaseUuidEntity implements Versioned, Updatable, Creatable, TenantEntity {
    private static final long serialVersionUID = 1486770495216989425L;

    @TenantId
    @Column(name = "TENANT_ID")
    private String tenantId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "FOLDERTYPE_ID")
    protected Foldertype foldertype;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ORGANIZATION_ID")
    protected Organization organization;

    @NotNull
    @Column(name = "KEY_", nullable = false)
    protected String key;

    @Column(name = "DESCRIPTION")
    protected String description;

    @Column(name = "UPDATE_TS")
    protected Date updateTs;

    @Column(name = "UPDATED_BY", length = 50)
    protected String updatedBy;

    @Column(name = "CREATE_TS")
    protected Date createTs;

    @Column(name = "CREATED_BY", length = 50)
    protected String createdBy;

    @Version
    @Column(name = "VERSION", nullable = false)
    protected Integer version;

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    @Override
    public Integer getVersion() {
        return version;
    }

    @Override
    public void setVersion(Integer version) {
        this.version = version;
    }

    @Override
    public String getCreatedBy() {
        return createdBy;
    }

    @Override
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    @Override
    public Date getCreateTs() {
        return createTs;
    }

    @Override
    public void setCreateTs(Date createTs) {
        this.createTs = createTs;
    }

    @Override
    public String getUpdatedBy() {
        return updatedBy;
    }

    @Override
    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    @Override
    public Date getUpdateTs() {
        return updateTs;
    }

    @Override
    public void setUpdateTs(Date updateTs) {
        this.updateTs = updateTs;
    }

    public Organization getOrganization() {
        return organization;
    }

    public void setOrganization(Organization organization) {
        this.organization = organization;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public Foldertype getFoldertype() {
        return foldertype;
    }

    public void setFoldertype(Foldertype foldertype) {
        this.foldertype = foldertype;
    }
}