package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.List;

@Table(name = "WFMARCHIVE_REST", indexes = {
        @Index(name = "IDX_WFMARCHIVE_REST", columnList = "TENANT_ID, DATABASE_ID, NAME")
})
@Entity(name = "wfmarchive_Rest")
@NamePattern("%s|name")
public class Rest extends StandardTenantEntity {
    private static final long serialVersionUID = -4186935819465603734L;

    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    private Database database;

    @Column(name = "DESCRIPTION")
    private String description;

    @NotNull
    @Column(name = "DECIMAL_FORMAT", nullable = false)
    private String decimalFormat;

    @NotNull
    @Column(name = "DATE_FORMAT", nullable = false)
    private String dateFormat;

    @Column(name = "ARRAY_FORMAT")
    private String arrayFormat;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "rest")
    private List<RestFields> restfields;

    public FieldArrayType getArrayFormat() {
        return arrayFormat == null ? null : FieldArrayType.fromId(arrayFormat);
    }

    public void setArrayFormat(FieldArrayType arrayFormat) {
        this.arrayFormat = arrayFormat == null ? null : arrayFormat.getId();
    }

    public List<RestFields> getRestfields() {
        return restfields;
    }

    public void setRestfields(List<RestFields> restfields) {
        this.restfields = restfields;
    }

    public DateFormatEnum getDateFormat() {
        return dateFormat == null ? null : DateFormatEnum.fromId(dateFormat);
    }

    public void setDateFormat(DateFormatEnum dateFormat) {
        this.dateFormat = dateFormat == null ? null : dateFormat.getId();
    }

    public DecimalFormatEnum getDecimalFormat() {
        return decimalFormat == null ? null : DecimalFormatEnum.fromId(decimalFormat);
    }

    public void setDecimalFormat(DecimalFormatEnum decimalFormat) {
        this.decimalFormat = decimalFormat == null ? null : decimalFormat.getId();
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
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