package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.core.TenantId;
import com.haulmont.cuba.core.entity.*;
import com.haulmont.cuba.core.entity.annotation.OnDeleteInverse;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.Entity;
import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.Date;

@Table(name = "WFMARCHIVE_DOCUMENTS_FOR_DELETION", indexes = {
        @Index(name = "IDX_WFMARCHIVE_DOCUMENTS_FOR_DELETION", columnList = "TENANT_ID, DATABASE_ID, DOCUMENT_TYPE, SORT_DATE")
})
@Entity(name = "wfmarchive_DocumentsForDeletion")
public class DocumentsForDeletion extends BaseUuidEntity implements Versioned, Updatable, Creatable, TenantEntity {
    private static final long serialVersionUID = -2569367479975016281L;

    @TenantId
    @Column(name = "TENANT_ID")
    private String tenantId;

    @OnDeleteInverse(DeletePolicy.CASCADE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DATABASE_ID")
    private Database database;

    @NotNull
    @Column(name = "DOCUMENT_ID", nullable = false)
    private String documentId;

    @NotNull
    @Column(name = "SORT_DATE", nullable = false)
    private LocalDate sortDate;

    @Column(name = "DOCUMENT_TYPE", nullable = false)
    @NotNull
    private String documentType;

    @Lob
    @Column(name = "META_DATA")
    private String metaData;

    @NotNull
    @Column(name = "DELETION_TYPE", nullable = false)
    private Integer deletionType;

    @Column(name = "CREATE_TS")
    private Date createTs;

    @Column(name = "CREATED_BY", length = 50)
    private String createdBy;

    @Column(name = "UPDATE_TS")
    private Date updateTs;

    @Column(name = "UPDATED_BY", length = 50)
    private String updatedBy;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String getDocumentType() {
        return documentType;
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

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Date getCreateTs() {
        return createTs;
    }

    public void setCreateTs(Date createTs) {
        this.createTs = createTs;
    }

    public DeletionTypeEnum getDeletionType() {
        return deletionType == null ? null : DeletionTypeEnum.fromId(deletionType);
    }

    public void setDeletionType(DeletionTypeEnum deletionType) {
        this.deletionType = deletionType == null ? null : deletionType.getId();
    }

    public String getMetaData() {
        return metaData;
    }

    public void setMetaData(String metaData) {
        this.metaData = metaData;
    }

    public LocalDate getSortDate() {
        return sortDate;
    }

    public void setSortDate(LocalDate sortDate) {
        this.sortDate = sortDate;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }
}