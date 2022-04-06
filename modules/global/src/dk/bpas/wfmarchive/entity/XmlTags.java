package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s|tag")
@Table(name = "WFMARCHIVE_XML_TAGS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_XML_TAGS", columnList = "TENANT_ID, XML_ID, TAG")
})
@Entity(name = "wfmarchive_XmlTags")
public class XmlTags extends StandardTenantEntity {
    private static final long serialVersionUID = 6647053822114698406L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "XML_ID")
    protected Xml xml;

    @Lob
    @Column(name = "TESTVALUE")
    protected String testvalue;

    @NotNull
    @Column(name = "TAG", nullable = false)
    protected String tag;

    public String getTestvalue() {
        return testvalue;
    }

    public void setTestvalue(String testvalue) {
        this.testvalue = testvalue;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public Xml getXml() {
        return xml;
    }

    public void setXml(Xml xml) {
        this.xml = xml;
    }
}