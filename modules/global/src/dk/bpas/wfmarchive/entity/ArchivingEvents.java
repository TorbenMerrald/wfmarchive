package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s|cabinet")
@Table(name = "WFMARCHIVE_ARCHIVING_EVENTS")
@Entity(name = "wfmarchive_ArchivingEvents")
public class ArchivingEvents extends StandardEntity {
    private static final long serialVersionUID = -2783784909230661611L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DOCUMENTTYPE_ID")
    protected DocumentType documenttype;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "CABINET_ID")
    protected Cabinet cabinet;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "KEYFIELD_ID")
    protected DocumentFields keyfield;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DESCFIELD_ID")
    protected DocumentFields descfield;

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

    public Cabinet getCabinet() {
        return cabinet;
    }

    public void setCabinet(Cabinet cabinet) {
        this.cabinet = cabinet;
    }

    public DocumentType getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(DocumentType documenttype) {
        this.documenttype = documenttype;
    }
}