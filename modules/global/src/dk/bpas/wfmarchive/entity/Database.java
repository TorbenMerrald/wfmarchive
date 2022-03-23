package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.List;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_DATABASE")
@Entity(name = "wfmarchive_Database")
public class Database extends StandardTenantEntity {
    private static final long serialVersionUID = 4995696540059631554L;

    @NotNull
    @Column(name = "NAME", nullable = false, unique = true)
    protected String name;

    @Column(name = "DESCRIPTION")
    protected String description;

    @JoinTable(name = "WFMARCHIVE_EXT_USER_DATABASE_LINK",
            joinColumns = @JoinColumn(name = "DATABASE_ID"),
            inverseJoinColumns = @JoinColumn(name = "EXT_USER_ID"))
    @ManyToMany
    private List<ExtUser> extUser;

    @Column(name = "ISERIES_DOCUMENT_MIGRATIONTABLE")
    private String iseriesDocumentMigrationtable;

    @Column(name = "ISERIES_DOCUMENT_MIGRATIONBLOBTABLE")
    private String iseriesDocumentMigrationblobtable;

    @Column(name = "ISERIES_DOCUMENT_WORKFLOWTABLE")
    private String iseriesDocumentWorkflowtable;

    @Column(name = "ISERIES_IS_CONVERT_ALL_TIF_TO_PDF")
    private Boolean iseriesIsConvertAllTifToPdf;

    @Column(name = "ISERIES_DOCUMENT_WORKFLOW_VALIDTYPES")
    private String iseriesDocumentWorkflowValidtypes;

    @Column(name = "ISERIES_PREPROCESS")
    private String iseriesPreprocess;

    @Column(name = "ISERIES_WFM_WORKFLOW")
    private String iseriesWfmWorkflow;

    @Column(name = "ISERIES_DOCUMENT_INTEGRATIONTABLE")
    private String iseriesDocumentIntegrationtable;

    @Column(name = "ISERIES_DOCUMENT_INTEGRATIONBLOBTABLE")
    private String iseriesDocumentIntegrationblobtable;

    @Column(name = "IS_RUN_MIGRATION_AGENTS")
    private Boolean isRunMigrationAgents;

    @Column(name = "IS_RUN_INTEGRATION_AGENTS")
    private Boolean isRunIntegrationAgents;

    @Column(name = "IS_RUN_FOLDER_AGENTS")
    private Boolean isRunFolderAgents;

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

    public String getIseriesDocumentIntegrationblobtable() {
        return iseriesDocumentIntegrationblobtable;
    }

    public void setIseriesDocumentIntegrationblobtable(String iseriesDocumentIntegrationblobtable) {
        this.iseriesDocumentIntegrationblobtable = iseriesDocumentIntegrationblobtable;
    }

    public String getIseriesDocumentIntegrationtable() {
        return iseriesDocumentIntegrationtable;
    }

    public void setIseriesDocumentIntegrationtable(String iseriesDocumentIntegrationtable) {
        this.iseriesDocumentIntegrationtable = iseriesDocumentIntegrationtable;
    }

    public void setIseriesIsConvertAllTifToPdf(Boolean iseriesIsConvertAllTifToPdf) {
        this.iseriesIsConvertAllTifToPdf = iseriesIsConvertAllTifToPdf;
    }

    public Boolean getIseriesIsConvertAllTifToPdf() {
        return iseriesIsConvertAllTifToPdf;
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

    public String getIseriesDocumentWorkflowtable() {
        return iseriesDocumentWorkflowtable;
    }

    public void setIseriesDocumentWorkflowtable(String iseriesDocumentWorkflowtable) {
        this.iseriesDocumentWorkflowtable = iseriesDocumentWorkflowtable;
    }

    public String getIseriesDocumentMigrationblobtable() {
        return iseriesDocumentMigrationblobtable;
    }

    public void setIseriesDocumentMigrationblobtable(String iseriesDocumentMigrationblobtable) {
        this.iseriesDocumentMigrationblobtable = iseriesDocumentMigrationblobtable;
    }

    public String getIseriesDocumentMigrationtable() {
        return iseriesDocumentMigrationtable;
    }

    public void setIseriesDocumentMigrationtable(String iseriesDocumentMigrationtable) {
        this.iseriesDocumentMigrationtable = iseriesDocumentMigrationtable;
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