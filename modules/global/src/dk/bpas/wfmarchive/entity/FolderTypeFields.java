package dk.bpas.wfmarchive.entity;

import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_FOLDER_TYPE_FIELDS")
@Entity(name = "wfmarchive_FolderTypeFields")
public class FolderTypeFields extends StandardEntity {
    private static final long serialVersionUID = -5019160108922017404L;

    @NotNull
    @Column(name = "TEXT", nullable = false)
    protected String text;

    @NotNull
    @Column(name = "FIELDNAME", nullable = false)
    protected String fieldname;

    @NotNull
    @Column(name = "COLUMNORDER", nullable = false)
    protected Integer columnorder;

    @Column(name = "SORTORDER")
    protected Integer sortorder;

    @NotNull
    @Column(name = "FIELDTYPE", nullable = false)
    protected String fieldtype;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FOLDERTYPE_ID")
    protected Foldertype foldertype;

    public Integer getSortorder() {
        return sortorder;
    }

    public void setSortorder(Integer sortorder) {
        this.sortorder = sortorder;
    }

    public Foldertype getFoldertype() {
        return foldertype;
    }

    public void setFoldertype(Foldertype foldertype) {
        this.foldertype = foldertype;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public FieldType getFieldtype() {
        return fieldtype == null ? null : FieldType.fromId(fieldtype);
    }

    public void setFieldtype(FieldType fieldtype) {
        this.fieldtype = fieldtype == null ? null : fieldtype.getId();
    }

    public Integer getColumnorder() {
        return columnorder;
    }

    public void setColumnorder(Integer columnorder) {
        this.columnorder = columnorder;
    }

    public String getFieldname() {
        return fieldname;
    }

    public void setFieldname(String fieldname) {
        this.fieldname = fieldname;
    }

}