package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s|xmltag")
@Table(name = "WFMARCHIVE_MAPPING_FIELDS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_MAPPING_FIELDS", columnList = "TENANT_ID, MAPPING_ID, DOCUMENTFIELD_ID")
})
@Entity(name = "wfmarchive_MappingFields")
public class MappingFields extends StandardTenantEntity {
    private static final long serialVersionUID = -770449205451439346L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MAPPING_ID")
    protected Mapping mapping;

    @Column(name = "FIXED")
    protected String fixed;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "XMLTAG_ID")
    protected XmlTags xmltag;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DOCUMENTFIELD_ID")
    protected DocumentFields documentfield;

    public String getFixed() {
        return fixed;
    }

    public void setFixed(String fixed) {
        this.fixed = fixed;
    }

    public DocumentFields getDocumentfield() {
        return documentfield;
    }

    public void setDocumentfield(DocumentFields documentfield) {
        this.documentfield = documentfield;
    }

    public XmlTags getXmltag() {
        return xmltag;
    }

    public void setXmltag(XmlTags xmltag) {
        this.xmltag = xmltag;
    }

    public Mapping getMapping() {
        return mapping;
    }

    public void setMapping(Mapping mapping) {
        this.mapping = mapping;
    }
}