package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.List;

@Table(name = "WFMARCHIVE_REST_MAPPING", indexes = {
        @Index(name = "IDX_WFMARCHIVE_REST_MAPPING", columnList = "TENANT_ID, DATABASE_ID, NAME")
})
@Entity(name = "wfmarchive_RestMapping")
@NamePattern("%s|name")
public class RestMapping extends StandardTenantEntity {
    private static final long serialVersionUID = 4463679766794849229L;


    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "REST_ID")
    protected Rest rest;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DOCUMENTTYPE_ID")
    protected DocumentType documenttype;

    @Column(name = "DESCRIPTION")
    private String description;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "restMapping")
    private List<RestMappingFields> restmappingfields;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<RestMappingFields> getRestmappingfields() {
        return restmappingfields;
    }

    public void setRestmappingfields(List<RestMappingFields> restmappingfields) {
        this.restmappingfields = restmappingfields;
    }


    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public DocumentType getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(DocumentType documenttype) {
        this.documenttype = documenttype;
    }

    public Rest getRest() {
        return rest;
    }

    public void setRest(Rest rest) {
        this.rest = rest;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

}