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
@Table(name = "WFMARCHIVE_DOCUMENT_FIELDS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_DOCUMENT_FIELDS", columnList = "TENANT_ID, DOCUMENTTYPE_ID, NAME")
})
@Entity(name = "wfmarchive_DocumentFields")
public class DocumentFields extends StandardTenantEntity {
    private static final long serialVersionUID = 2061643087028653576L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DOCUMENTTYPE_ID")
    protected DocumentType documenttype;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @Column(name = "DESCRIPTION")
    private String description;

    @NotNull
    @Column(name = "FIELDTYPE", nullable = false)
    protected String fieldtype;

    @Column(name = "REQUIRED")
    protected Boolean required;

    @Column(name = "MANUAL")
    private Boolean manual;

    @Column(name = "MANUALSORT")
    private Integer manualsort;

    @Column(name = "ISARRAY")
    private Boolean isarray;

    @Composition
    @OnDelete(DeletePolicy.DENY)
    @OneToMany(mappedBy = "documentfield")
    private List<RestMappingFields> restmappingfields;

    @Composition
    @OnDelete(DeletePolicy.DENY)
    @OneToMany(mappedBy = "documentfield")
    private List<MappingFields> mappingfields;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FIELDVALIDATIONSCRIPT_ID")
    private FieldValidationScript fieldvalidationscript;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SQL_LOOKUP_DEFINITION_ID")
    private SqlLookupDefinition sqlLookupDefinition;

    public SqlLookupDefinition getSqlLookupDefinition() {
        return sqlLookupDefinition;
    }

    public void setSqlLookupDefinition(SqlLookupDefinition sqlLookupDefinition) {
        this.sqlLookupDefinition = sqlLookupDefinition;
    }

    public FieldValidationScript getFieldvalidationscript() {
        return fieldvalidationscript;
    }

    public void setFieldvalidationscript(FieldValidationScript fieldvalidationscript) {
        this.fieldvalidationscript = fieldvalidationscript;
    }

    public Boolean getIsarray() {
        return isarray;
    }

    public void setIsarray(Boolean isarray) {
        this.isarray = isarray;
    }

    public List<MappingFields> getMappingfields() {
        return mappingfields;
    }

    public void setMappingfields(List<MappingFields> mappingfields) {
        this.mappingfields = mappingfields;
    }

    public List<RestMappingFields> getRestmappingfields() {
        return restmappingfields;
    }

    public void setRestmappingfields(List<RestMappingFields> restmappingfields) {
        this.restmappingfields = restmappingfields;
    }

    public Integer getManualsort() {
        return manualsort;
    }

    public void setManualsort(Integer manualsort) {
        this.manualsort = manualsort;
    }

    public Boolean getManual() {
        return manual;
    }

    public void setManual(Boolean manual) {
        this.manual = manual;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getRequired() {
        return required;
    }

    public void setRequired(Boolean required) {
        this.required = required;
    }

    public FieldType getFieldtype() {
        return fieldtype == null ? null : FieldType.fromId(fieldtype);
    }

    public void setFieldtype(FieldType fieldtype) {
        this.fieldtype = fieldtype == null ? null : fieldtype.getId();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public DocumentType getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(DocumentType documenttype) {
        this.documenttype = documenttype;
    }
}