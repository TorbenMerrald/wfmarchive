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
@Table(name = "WFMARCHIVE_DATABASE", indexes = {
        @Index(name = "IDX_WFMARCHIVE_DATABASE_UNQ", columnList = "TENANT_ID, NAME", unique = true)
})
@Entity(name = "wfmarchive_Database")
public class Database extends StandardTenantEntity {
    private static final long serialVersionUID = 4995696540059631554L;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @Column(name = "DESCRIPTION")
    protected String description;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<DatabaseAccessRole> databaseaccess;

    @JoinTable(name = "WFMARCHIVE_EXT_USER_DATABASE_LINK",
            joinColumns = @JoinColumn(name = "DATABASE_ID"),
            inverseJoinColumns = @JoinColumn(name = "EXT_USER_ID"))
    @ManyToMany
    private List<ExtUser> extUser;

    @Column(name = "ISERIES_LIBRARY")
    private String iseriesLibrary;

    @Column(name = "ISERIES_TENANT_LIBRARY")
    private String iseriesTenantLibrary;

    @Column(name = "ISERIES_IS_CONVERT_ALL_TIF_TO_PDF")
    private Boolean iseriesIsConvertAllTifToPdf;

    @Column(name = "ISERIES_DOCUMENT_WORKFLOW_VALIDTYPES")
    private String iseriesDocumentWorkflowValidtypes;

    @Column(name = "ISERIES_PREPROCESS")
    private String iseriesPreprocess;

    @Column(name = "ISERIES_WFM_WORKFLOW")
    private String iseriesWfmWorkflow;

    @Column(name = "IS_RUN_MIGRATION_AGENTS")
    private Boolean isRunMigrationAgents;

    @Column(name = "IS_RUN_INTEGRATION_AGENTS")
    private Boolean isRunIntegrationAgents;

    @Column(name = "IS_RUN_FOLDER_AGENTS")
    private Boolean isRunFolderAgents;

    public String getIseriesTenantLibrary() {
        return iseriesTenantLibrary;
    }

    public void setIseriesTenantLibrary(String iseriesTenantLibrary) {
        this.iseriesTenantLibrary = iseriesTenantLibrary;
    }

    public List<DatabaseAccessRole> getDatabaseaccess() {
        return databaseaccess;
    }

    public void setDatabaseaccess(List<DatabaseAccessRole> databaseaccess) {
        this.databaseaccess = databaseaccess;
    }

    public String getIseriesLibrary() {
        return iseriesLibrary;
    }

    public void setIseriesLibrary(String iseriesLibrary) {
        this.iseriesLibrary = iseriesLibrary;
    }

    public Boolean getIsRunFolderAgents() {
        return isRunFolderAgents;
    }

    public void setIsRunFolderAgents(Boolean isRunFolderAgents) {
        this.isRunFolderAgents = isRunFolderAgents;
    }

    public Boolean getIsRunIntegrationAgents() {
        return isRunIntegrationAgents;
    }

    public void setIsRunIntegrationAgents(Boolean isRunIntegrationAgents) {
        this.isRunIntegrationAgents = isRunIntegrationAgents;
    }

    public Boolean getIsRunMigrationAgents() {
        return isRunMigrationAgents;
    }

    public void setIsRunMigrationAgents(Boolean isRunMigrationAgents) {
        this.isRunMigrationAgents = isRunMigrationAgents;
    }

    public Boolean getIseriesIsConvertAllTifToPdf() {
        return iseriesIsConvertAllTifToPdf;
    }

    public void setIseriesIsConvertAllTifToPdf(Boolean iseriesIsConvertAllTifToPdf) {
        this.iseriesIsConvertAllTifToPdf = iseriesIsConvertAllTifToPdf;
    }

    public String getIseriesWfmWorkflow() {
        return iseriesWfmWorkflow;
    }

    public void setIseriesWfmWorkflow(String iseriesWfmWorkflow) {
        this.iseriesWfmWorkflow = iseriesWfmWorkflow;
    }

    public String getIseriesPreprocess() {
        return iseriesPreprocess;
    }

    public void setIseriesPreprocess(String iseriesPreprocess) {
        this.iseriesPreprocess = iseriesPreprocess;
    }

    public String getIseriesDocumentWorkflowValidtypes() {
        return iseriesDocumentWorkflowValidtypes;
    }

    public void setIseriesDocumentWorkflowValidtypes(String iseriesDocumentWorkflowValidtypes) {
        this.iseriesDocumentWorkflowValidtypes = iseriesDocumentWorkflowValidtypes;
    }

    public List<ExtUser> getExtUser() {
        return extUser;
    }

    public void setExtUser(List<ExtUser> extUser) {
        this.extUser = extUser;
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