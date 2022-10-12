package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_REST_MAPPING_FIELDS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_REST_MAPPING_FIELDS_UNQ", columnList = "TENANT_ID, RESTMAPPING_ID, DOCUMENTFIELD_ID", unique = true)
})
@Entity(name = "wfmarchive_RestMappingFields")
public class RestMappingFields extends StandardTenantEntity {
    private static final long serialVersionUID = -9066310347255600613L;


    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "RESTMAPPING_ID")
    protected RestMapping restMapping;

    @Column(name = "FIXED")
    protected String fixed;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "RESTFIELDS_ID")
    protected RestFields restFields;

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

    public RestFields getRestFields() {
        return restFields;
    }

    public void setRestFields(RestFields restFields) {
        this.restFields = restFields;
    }

    public RestMapping getRestMapping() {
        return restMapping;
    }

    public void setRestMapping(RestMapping restMapping) {
        this.restMapping = restMapping;
    }

}