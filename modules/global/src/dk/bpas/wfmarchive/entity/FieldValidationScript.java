package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Table(name = "WFMARCHIVE_FIELD_VALIDATION_SCRIPT", indexes = {
        @Index(name = "IDX_WFMARCHIVE_FIELD_VALIDATION_SCRIPT_UNQ", columnList = "TENANT_ID, DATABASE_ID, NAME", unique = true)
})
@Entity(name = "wfmarchive_FieldValidationScript")
@NamePattern("%s|name")
public class FieldValidationScript extends StandardTenantEntity {
    private static final long serialVersionUID = 5205957920399584338L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DATABASE_ID")
    private Database database;

    @NotNull
    @Column(name = "NAME", nullable = false)
    private String name;

    @Column(name = "DESCRIPTION")
    private String description;

    @Lob
    @Column(name = "SCRIPT")
    private String script;

    @Lob
    @Column(name = "PREFILL_SCRIPT")
    private String prefillScript;

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public String getScript() {
        return script;
    }

    public void setScript(String script) {
        this.script = script;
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

    public String getPrefillScript() {
        return prefillScript;
    }

    public void setPrefillScript(String prefillScript) {
        this.prefillScript = prefillScript;
    }
}