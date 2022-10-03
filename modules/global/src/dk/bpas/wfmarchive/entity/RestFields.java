package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_REST_FIELDS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_REST_FIELDS_UNQ", columnList = "TENANT_ID, REST_ID, FIELD", unique = true)
})
@Entity(name = "wfmarchive_RestFields")
@NamePattern("%s|field")
public class RestFields extends StandardTenantEntity {
    private static final long serialVersionUID = -7045596577537334876L;

    @NotNull
    @Column(name = "FIELD", nullable = false)
    private String field;

    @Column(name = "TESTVALUE")
    private String testvalue;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "REST_ID")
    private Rest rest;

    public Rest getRest() {
        return rest;
    }

    public void setRest(Rest rest) {
        this.rest = rest;
    }

    public String getTestvalue() {
        return testvalue;
    }

    public void setTestvalue(String testvalue) {
        this.testvalue = testvalue;
    }

    public String getField() {
        return field;
    }

    public void setField(String field) {
        this.field = field;
    }
}