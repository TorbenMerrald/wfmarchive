package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.List;

@Table(name = "WFMARCHIVE_SQL_LOOKUP_DEFINITION")
@Entity(name = "wfmarchive_SqlLookupDefinition")
@NamePattern("%s|name")
public class SqlLookupDefinition extends StandardTenantEntity {
    private static final long serialVersionUID = -2215169179904926244L;

    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "sqlLookupDefinition")
    private List<SqlLookupColumnFields> sqlLookupFields;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    private Database database;

    @Column(name = "DESCRIPTION")
    private String description;

    @NotNull
    @Column(name = "SQL_QUERY", nullable = false)
    private String sqlQuery;

    @NotNull
    @Column(name = "DISPLAY_COLUMN", nullable = false)
    private String displayColumn;

    @NotNull
    @Column(name = "RETURN_COLUMN", nullable = false)
    private String returnColumn;

    @Column(name = "COLUMN_HEADER")
    private String columnHeader;

    public List<SqlLookupColumnFields> getSqlLookupFields() {
        return sqlLookupFields;
    }

    public void setSqlLookupFields(List<SqlLookupColumnFields> sqlLookupFields) {
        this.sqlLookupFields = sqlLookupFields;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public String getColumnHeader() {
        return columnHeader;
    }

    public void setColumnHeader(String columnHeader) {
        this.columnHeader = columnHeader;
    }

    public String getReturnColumn() {
        return returnColumn;
    }

    public void setReturnColumn(String returnColumn) {
        this.returnColumn = returnColumn;
    }

    public String getDisplayColumn() {
        return displayColumn;
    }

    public void setDisplayColumn(String displayColumn) {
        this.displayColumn = displayColumn;
    }

    public String getSqlQuery() {
        return sqlQuery;
    }

    public void setSqlQuery(String sqlQuery) {
        this.sqlQuery = sqlQuery;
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