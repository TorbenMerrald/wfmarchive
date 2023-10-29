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

@NamePattern("%s - %s|name,description")
@Table(name = "WFMARCHIVE_DOCUMENT_TYPE", indexes = {
        @Index(name = "IDX_WFMARCHIVE_DOCUMENT_TYPE_UNQ", columnList = "TENANT_ID, DATABASE_ID, NAME", unique = true)
})
@Entity(name = "wfmarchive_DocumentType")
public class DocumentType extends StandardTenantEntity {
    private static final long serialVersionUID = 8811934885315874230L;


    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @Column(name = "POSTPROCESSING")
    protected String postprocessing;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @Column(name = "DESCRIPTION")
    protected String description;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "documenttype")
    protected List<DocumentFields> documentfields;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "documenttype")
    protected List<ArchivingEvents> archivingevents;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DEMOFILE_ID")
    protected FileDescriptor demofile;

    @Column(name = "ENABLED")
    protected Boolean enabled;

    @Column(name = "MANUAL")
    private Boolean manual;

    @Column(name = "DELETEOLDDOCS")
    private Boolean deleteolddocs;

    @Column(name = "DELETEAFTERMONTHS")
    private Integer deleteaftermonths;

    @Column(name = "DELETEMETHOD")
    private String deletemethod;

    @Column(name = "SECURED")
    private Boolean secured;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "documenttype")
    private List<DocumentTypeAccessRole> documenttypeaccess;

    public List<DocumentTypeAccessRole> getDocumenttypeaccess() {
        return documenttypeaccess;
    }

    public void setDocumenttypeaccess(List<DocumentTypeAccessRole> documenttypeaccess) {
        this.documenttypeaccess = documenttypeaccess;
    }

    public Boolean getSecured() {
        return secured;
    }

    public void setSecured(Boolean secured) {
        this.secured = secured;
    }

    public DeletionMethodEnum getDeletemethod() {
        return deletemethod == null ? null : DeletionMethodEnum.fromId(deletemethod);
    }

    public void setDeletemethod(DeletionMethodEnum deletemethod) {
        this.deletemethod = deletemethod == null ? null : deletemethod.getId();
    }

    public Integer getDeleteaftermonths() {
        return deleteaftermonths;
    }

    public void setDeleteaftermonths(Integer deleteaftermonths) {
        this.deleteaftermonths = deleteaftermonths;
    }

    public Boolean getDeleteolddocs() {
        return deleteolddocs;
    }

    public void setDeleteolddocs(Boolean deleteenabled) {
        this.deleteolddocs = deleteenabled;
    }

    public Boolean getManual() {
        return manual;
    }

    public void setManual(Boolean manual) {
        this.manual = manual;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public FileDescriptor getDemofile() {
        return demofile;
    }

    public void setDemofile(FileDescriptor demofile) {
        this.demofile = demofile;
    }

    public String getPostprocessing() {
        return postprocessing;
    }

    public void setPostprocessing(String postprocessing) {
        this.postprocessing = postprocessing;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }


    public List<ArchivingEvents> getArchivingevents() {
        return archivingevents;
    }

    public void setArchivingevents(List<ArchivingEvents> archivingevents) {
        this.archivingevents = archivingevents;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<DocumentFields> getDocumentfields() {
        return documentfields;
    }

    public void setDocumentfields(List<DocumentFields> documentfields) {
        this.documentfields = documentfields;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}