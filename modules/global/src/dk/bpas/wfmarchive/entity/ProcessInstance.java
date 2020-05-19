package dk.bpas.wfmarchive.entity;

import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_PROCESS_INSTANCE")
@Entity(name = "wfmarchive_ProcessInstance")
public class ProcessInstance extends StandardEntity {
    private static final long serialVersionUID = 3845546681232397691L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @NotNull
    @Column(name = "OBJECTID", nullable = false)
    protected String objectid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PROCESS_ID")
    protected Process process;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PROCESSSTEP_ID")
    protected ProcessSteps processstep;

    @Lob
    @Column(name = "LASTCALL")
    protected String lastcall;

    @Lob
    @Column(name = "LASTRESULT")
    protected String lastresult;

    public String getLastresult() {
        return lastresult;
    }

    public void setLastresult(String lastresult) {
        this.lastresult = lastresult;
    }

    public String getLastcall() {
        return lastcall;
    }

    public void setLastcall(String lastcall) {
        this.lastcall = lastcall;
    }

    public ProcessSteps getProcessstep() {
        return processstep;
    }

    public void setProcessstep(ProcessSteps processstep) {
        this.processstep = processstep;
    }

    public Process getProcess() {
        return process;
    }

    public void setProcess(Process process) {
        this.process = process;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public String getObjectid() {
        return objectid;
    }

    public void setObjectid(String objectid) {
        this.objectid = objectid;
    }
}