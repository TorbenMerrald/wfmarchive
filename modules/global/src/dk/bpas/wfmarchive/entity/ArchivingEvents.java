package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.annotation.PublishEntityChangedEvents;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s %s|documenttype,foldertype")
@Table(name = "WFMARCHIVE_ARCHIVING_EVENTS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_ARCHIVING_EVENTS", columnList = "TENANT_ID, DOCUMENTTYPE_ID, FOLDERTYPE_ID")
})
@Entity(name = "wfmarchive_ArchivingEvents")
@PublishEntityChangedEvents
public class ArchivingEvents extends StandardTenantEntity {
    private static final long serialVersionUID = -2783784909230661611L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DOCUMENTTYPE_ID")
    protected DocumentType documenttype;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "FOLDERTYPE_ID")
    protected Foldertype foldertype;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "KEYFIELD_ID")
    protected DocumentFields keyfield;

    @Column(name = "ISARRAY")
    private Boolean isarray;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DESCFIELD_ID")
    protected DocumentFields descfield;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ORGFIELD_ID")
    protected DocumentFields orgfield;

    public Boolean getIsarray() {
        return isarray;
    }

    public void setIsarray(Boolean isarray) {
        this.isarray = isarray;
    }

    public DocumentFields getOrgfield() {
        return orgfield;
    }

    public void setOrgfield(DocumentFields orgfield) {
        this.orgfield = orgfield;
    }

    public Foldertype getFoldertype() {
        return foldertype;
    }

    public void setFoldertype(Foldertype foldertype) {
        this.foldertype = foldertype;
    }

    public DocumentFields getDescfield() {
        return descfield;
    }

    public void setDescfield(DocumentFields descfield) {
        this.descfield = descfield;
    }

    public DocumentFields getKeyfield() {
        return keyfield;
    }

    public void setKeyfield(DocumentFields keyfield) {
        this.keyfield = keyfield;
    }

    public DocumentType getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(DocumentType documenttype) {
        this.documenttype = documenttype;
    }
}