package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.cuba.security.entity.Role;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE", indexes = {
        @Index(name = "IDX_WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE", columnList = "TENANT_ID, DOCUMENTTYPE_ID, ROLE_ID")
})
@Entity(name = "wfmarchive_DocumentTypeAccessRole")
public class DocumentTypeAccessRole extends StandardTenantEntity {
    private static final long serialVersionUID = 2453980827594240182L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DOCUMENTTYPE_ID")
    private DocumentType documenttype;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ROLE_ID")
    private Role role;

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public DocumentType getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(DocumentType documenttype) {
        this.documenttype = documenttype;
    }
}