package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.List;

@NamePattern("%s - %s|name,description")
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

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<Mapping> mappings;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<RestMapping> restmappings;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<Rest> rests;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<Workflows> workflows;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<Xml> xmls;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<UserDatabase> userdatabases;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<FolderPolling> folderpollings;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<Foldertype> foldertypes;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "database")
    private List<DocumentType> documenttypes;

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

    @Column(name = "IS_S3ENABLED")
    private Boolean isS3enabled;

    @Column(name = "IS_USE_SHARED_EMAIL")
    private Boolean isUseSharedEmail;

    @Column(name = "SHARED_EMAIL_ADDRESS")
    private String sharedEmailAddress;

    @Column(name = "IS_KEYCLOAK_ENABLED")
    private Boolean isKeycloakEnabled;

    public Boolean getIsKeycloakEnabled() {
        return isKeycloakEnabled;
    }

    public void setIsKeycloakEnabled(Boolean isKeycloakEnabled) {
        this.isKeycloakEnabled = isKeycloakEnabled;
    }

    public String getSharedEmailAddress() {
        return sharedEmailAddress;
    }

    public void setSharedEmailAddress(String sharedEmailAddress) {
        this.sharedEmailAddress = sharedEmailAddress;
    }

    public Boolean getIsUseSharedEmail() {
        return isUseSharedEmail;
    }

    public void setIsUseSharedEmail(Boolean isUseSharedEmail) {
        this.isUseSharedEmail = isUseSharedEmail;
    }

    public Boolean getIsS3enabled() {
        return isS3enabled;
    }

    public void setIsS3enabled(Boolean isS3enabled) {
        this.isS3enabled = isS3enabled;
    }

    public List<RestMapping> getRestmappings() {
        return restmappings;
    }

    public void setRestmappings(List<RestMapping> restmappings) {
        this.restmappings = restmappings;
    }

    public List<Foldertype> getFoldertypes() {
        return foldertypes;
    }

    public void setFoldertypes(List<Foldertype> foldertypes) {
        this.foldertypes = foldertypes;
    }

    public List<FolderPolling> getFolderpollings() {
        return folderpollings;
    }

    public void setFolderpollings(List<FolderPolling> folderpollings) {
        this.folderpollings = folderpollings;
    }

    public List<UserDatabase> getUserdatabases() {
        return userdatabases;
    }

    public void setUserdatabases(List<UserDatabase> userdatabases) {
        this.userdatabases = userdatabases;
    }

    public List<Xml> getXmls() {
        return xmls;
    }

    public void setXmls(List<Xml> xmls) {
        this.xmls = xmls;
    }

    public List<Workflows> getWorkflows() {
        return workflows;
    }

    public void setWorkflows(List<Workflows> workflows) {
        this.workflows = workflows;
    }

    public List<Rest> getRests() {
        return rests;
    }

    public void setRests(List<Rest> rests) {
        this.rests = rests;
    }

    public List<Mapping> getMappings() {
        return mappings;
    }

    public void setMappings(List<Mapping> mappings) {
        this.mappings = mappings;
    }

    public List<DocumentType> getDocumenttypes() {
        return documenttypes;
    }

    public void setDocumenttypes(List<DocumentType> documenttypes) {
        this.documenttypes = documenttypes;
    }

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