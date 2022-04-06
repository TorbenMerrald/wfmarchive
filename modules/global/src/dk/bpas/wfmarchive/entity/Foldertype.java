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
@Table(name = "WFMARCHIVE_FOLDERTYPE", indexes = {
        @Index(name = "IDX_WFMARCHIVE_FOLDERTYPE_UNQ", columnList = "TENANT_ID, DATABASE_ID, NAME", unique = true),
        @Index(name = "IDX_WFMARCHIVE_FOLDERTYPE", columnList = "TENANT_ID, DATABASE_ID")
})
@Entity(name = "wfmarchive_Foldertype")
public class Foldertype extends StandardTenantEntity {
    private static final long serialVersionUID = 4080227330170908206L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "foldertype")
    protected List<FolderKeys> folderkeys;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "foldertype")
    protected List<FolderTypeFields> foldertypefields;

    @Column(name = "DISPLAYINFOLDER")
    protected Boolean displayinfolder;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @NotNull
    @Column(name = "SORT", nullable = false)
    private String sort;

    @Column(name = "CAPTIONKEY")
    protected String captionkey;

    @Column(name = "CAPTIONDESCRIPTION")
    protected String captiondescription;

    @Column(name = "DESCRIPTION")
    protected String description;

    @Lob
    @Column(name = "URLSEARCH")
    protected String urlsearch;

    public SortOrderEnum getSort() {
        return sort == null ? null : SortOrderEnum.fromId(sort);
    }

    public void setSort(SortOrderEnum sort) {
        this.sort = sort == null ? null : sort.getId();
    }

    public String getCaptiondescription() {
        return captiondescription;
    }

    public void setCaptiondescription(String captiondescription) {
        this.captiondescription = captiondescription;
    }

    public String getCaptionkey() {
        return captionkey;
    }

    public void setCaptionkey(String captionkey) {
        this.captionkey = captionkey;
    }

    public Boolean getDisplayinfolder() {
        return displayinfolder;
    }

    public void setDisplayinfolder(Boolean displayinfolder) {
        this.displayinfolder = displayinfolder;
    }

    public List<FolderKeys> getFolderkeys() {
        return folderkeys;
    }

    public void setFolderkeys(List<FolderKeys> folderkeys) {
        this.folderkeys = folderkeys;
    }

    public String getUrlsearch() {
        return urlsearch;
    }

    public void setUrlsearch(String urlsearch) {
        this.urlsearch = urlsearch;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public List<FolderTypeFields> getFoldertypefields() {
        return foldertypefields;
    }

    public void setFoldertypefields(List<FolderTypeFields> foldertypefields) {
        this.foldertypefields = foldertypefields;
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