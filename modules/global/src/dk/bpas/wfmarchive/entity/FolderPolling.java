package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_FOLDER_POLLING")
@Entity(name = "wfmarchive_FolderPolling")
public class FolderPolling extends StandardEntity {
    private static final long serialVersionUID = 1314079490588589362L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @Column(name = "NAME")
    protected String name;

    @Column(name = "SCHEDULE")
    protected String schedule;

    @Column(name = "CLEANUPSCHEDULE")
    protected String cleanupschedule;

    @Column(name = "CLEANUP_DAYS")
    protected Integer cleanupDays;

    @NotNull
    @Column(name = "POLLINGTYPE", nullable = false)
    protected String pollingtype;

    @NotNull
    @Column(name = "ENABLED", nullable = false)
    protected Boolean enabled = false;

    @NotNull
    @Column(name = "FROM_FOLDER", nullable = false)
    protected String fromFolder;

    @NotNull
    @Column(name = "TO_FOLDER", nullable = false)
    protected String toFolder;

    @Column(name = "TO_DOMAIN")
    protected String toDomain;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENTTYPE_ID")
    protected DocumentType documenttype;

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public DocumentType getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(DocumentType documenttype) {
        this.documenttype = documenttype;
    }

    public String getToDomain() {
        return toDomain;
    }

    public void setToDomain(String toDomain) {
        this.toDomain = toDomain;
    }

    public Integer getCleanupDays() {
        return cleanupDays;
    }

    public void setCleanupDays(Integer cleanupDays) {
        this.cleanupDays = cleanupDays;
    }

    public String getCleanupschedule() {
        return cleanupschedule;
    }

    public void setCleanupschedule(String cleanupschedule) {
        this.cleanupschedule = cleanupschedule;
    }

    public String getSchedule() {
        return schedule;
    }

    public void setSchedule(String schedule) {
        this.schedule = schedule;
    }

    public PollingTypeEnum getPollingtype() {
        return pollingtype == null ? null : PollingTypeEnum.fromId(pollingtype);
    }

    public void setPollingtype(PollingTypeEnum pollingtype) {
        this.pollingtype = pollingtype == null ? null : pollingtype.getId();
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getToFolder() {
        return toFolder;
    }

    public void setToFolder(String toFolder) {
        this.toFolder = toFolder;
    }

    public String getFromFolder() {
        return fromFolder;
    }

    public void setFromFolder(String fromFolder) {
        this.fromFolder = fromFolder;
    }
}