package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS")
@Entity(name = "wfmarchive_SqlLookupColumnFields")
@NamePattern("%s|name")
public class SqlLookupColumnFields extends StandardTenantEntity {
    private static final long serialVersionUID = -6252071371932139230L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "SQLLOOKUPDEFINITION_ID")
    private SqlLookupDefinition sqlLookupDefinition;

    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @NotNull
    @Column(name = "FIELDTYPE", nullable = false)
    private String fieldtype;

    @NotNull
    @Column(name = "CAPTION", nullable = false)
    private String caption;

    public FieldType getFieldtype() {
        return fieldtype == null ? null : FieldType.fromId(fieldtype);
    }

    public void setFieldtype(FieldType fieldtype) {
        this.fieldtype = fieldtype == null ? null : fieldtype.getId();
    }

    public SqlLookupDefinition getSqlLookupDefinition() {
        return sqlLookupDefinition;
    }

    public void setSqlLookupDefinition(SqlLookupDefinition sqlLookupDefinition) {
        this.sqlLookupDefinition = sqlLookupDefinition;
    }

    public String getCaption() {
        return caption;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}