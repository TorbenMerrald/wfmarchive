package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_PROCESS_STEPS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_PROCESS_STEPS_UNQ", columnList = "PROCESS_ID, ORDER_, NAME", unique = true)
})
@Entity(name = "wfmarchive_ProcessSteps")
public class ProcessSteps extends StandardEntity {
    private static final long serialVersionUID = 7897462177787247582L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PROCESS_ID")
    protected Process process;

    @NotNull
    @Column(name = "ORDER_", nullable = false)
    protected Integer order;

    @NotNull
    @Column(name = "NAME", nullable = false)
    protected String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getOrder() {
        return order;
    }

    public void setOrder(Integer order) {
        this.order = order;
    }

    public Process getProcess() {
        return process;
    }

    public void setProcess(Process process) {
        this.process = process;
    }
}