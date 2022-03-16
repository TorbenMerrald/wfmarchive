package dk.bpas.wfmarchive.entity;

import com.haulmont.addon.sdbmt.entity.StandardTenantEntity;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;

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