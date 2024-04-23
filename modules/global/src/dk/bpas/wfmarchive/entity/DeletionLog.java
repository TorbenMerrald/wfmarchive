package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.cuba.core.entity.annotation.OnDeleteInverse;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Table(name = "WFMARCHIVE_DELETION_LOG")
@Entity(name = "wfmarchive_DeletionLog")
public class DeletionLog extends StandardTenantEntity {
    private static final long serialVersionUID = -334223384277923859L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    private Database database;

    @Column(name = "DELETION_METHOD")
    private String deletionMethod;

    @NotNull
    @OnDeleteInverse(DeletePolicy.CASCADE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DOCUMENT_TYPE_ID")
    private DocumentType documentType;

    @Column(name = "MONTH_")
    private Integer month;

    @Column(name = "DELETE_BEFORE")
    private LocalDate deleteBefore;

    @Column(name = "ACTION_")
    private String action;

    @Column(name = "COUNT_")
    private Integer count;

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public DeletionMethodEnum getDeletionMethod() {
        return deletionMethod == null ? null : DeletionMethodEnum.fromId(deletionMethod);
    }

    public void setDeletionMethod(DeletionMethodEnum deletionMethod) {
        this.deletionMethod = deletionMethod == null ? null : deletionMethod.getId();
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public Integer getCount() {
        return count;
    }

    public void setCount(Integer count) {
        this.count = count;
    }

    public LocalDate getDeleteBefore() {
        return deleteBefore;
    }

    public void setDeleteBefore(LocalDate deleteBefore) {
        this.deleteBefore = deleteBefore;
    }

    public Integer getMonth() {
        return month;
    }

    public void setMonth(Integer month) {
        this.month = month;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(DocumentType documentType) {
        this.documentType = documentType;
    }
}