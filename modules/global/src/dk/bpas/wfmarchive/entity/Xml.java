package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.FileDescriptor;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.List;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_XML", indexes = {
        @Index(name = "IDX_WFMARCHIVE_XML", columnList = "TENANT_ID, DATABASE_ID, NAME")
})
@Entity(name = "wfmarchive_Xml")
public class Xml extends StandardTenantEntity {
    private static final long serialVersionUID = -5702082290207112770L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @Column(name = "DESCRIPTION")
    protected String description;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "xml")
    protected List<XmlTags> xmltags;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FILE_ID")
    protected FileDescriptor file;

    @NotNull
    @Column(name = "DECIMAL_FORMAT", nullable = false)
    protected String decimalFormat;

    @NotNull
    @Column(name = "DATE_FORMAT", nullable = false)
    protected String dateFormat;

    public DateFormatEnum getDateFormat() {
        return dateFormat == null ? null : DateFormatEnum.fromId(dateFormat);
    }

    public void setDateFormat(DateFormatEnum dateFormat) {
        this.dateFormat = dateFormat == null ? null : dateFormat.getId();
    }

    public void setDecimalFormat(DecimalFormatEnum decimalFormat) {
        this.decimalFormat = decimalFormat == null ? null : decimalFormat.getId();
    }

    public DecimalFormatEnum getDecimalFormat() {
        return decimalFormat == null ? null : DecimalFormatEnum.fromId(decimalFormat);
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public FileDescriptor getFile() {
        return file;
    }

    public void setFile(FileDescriptor file) {
        this.file = file;
    }

    public List<XmlTags> getXmltags() {
        return xmltags;
    }

    public void setXmltags(List<XmlTags> xmltags) {
        this.xmltags = xmltags;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}