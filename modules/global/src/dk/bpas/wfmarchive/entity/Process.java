package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.util.List;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_PROCESS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_PROCESS_UNQ", columnList = "DATABASE_ID, NAME", unique = true)
})
@Entity(name = "wfmarchive_Process")
public class Process extends StandardEntity {
    private static final long serialVersionUID = -7812006844861726817L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    protected Database database;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "process")
    protected List<ProcessSteps> processsteps;

    public List<ProcessSteps> getProcesssteps() {
        return processsteps;
    }

    public void setProcesssteps(List<ProcessSteps> processsteps) {
        this.processsteps = processsteps;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }
}