package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.List;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_MAPPING", indexes = {
        @Index(name = "IDX_WFMARCHIVE_MAPPING", columnList = "TENANT_ID, DATABASE_ID, DOCUMENTTYPE_ID")
})
@Entity(name = "wfmarchive_Mapping")
public class Mapping extends StandardTenantEntity {
    private static final long serialVersionUID = 1032012013443152851L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "XML_ID")
    protected Xml xml;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DOCUMENTTYPE_ID")
    protected DocumentType documenttype;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "mapping")
    protected List<MappingFields> mappingfields;

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public List<MappingFields> getMappingfields() {
        return mappingfields;
    }

    public void setMappingfields(List<MappingFields> mappingfields) {
        this.mappingfields = mappingfields;
    }

    public DocumentType getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(DocumentType documenttype) {
        this.documenttype = documenttype;
    }

    public Xml getXml() {
        return xml;
    }

    public void setXml(Xml xml) {
        this.xml = xml;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}