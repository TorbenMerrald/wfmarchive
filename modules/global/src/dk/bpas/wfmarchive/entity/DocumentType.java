package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.OneToMany;
import javax.persistence.Table;
import javax.validation.constraints.NotNull;
import java.util.List;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_DOCUMENT_TYPE")
@Entity(name = "wfmarchive_DocumentType")
public class DocumentType extends StandardEntity {
    private static final long serialVersionUID = 8811934885315874230L;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @Column(name = "DESCRIPTION")
    protected String description;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "documenttype")
    protected List<DocumentFields> documentfields;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "documenttype")
    protected List<ArchivingEvents> archivingevents;

    public List<ArchivingEvents> getArchivingevents() {
        return archivingevents;
    }

    public void setArchivingevents(List<ArchivingEvents> archivingevents) {
        this.archivingevents = archivingevents;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<DocumentFields> getDocumentfields() {
        return documentfields;
    }

    public void setDocumentfields(List<DocumentFields> documentfields) {
        this.documentfields = documentfields;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}