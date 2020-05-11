package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.Composition;
import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;
import com.haulmont.cuba.core.entity.annotation.OnDelete;
import com.haulmont.cuba.core.global.DeletePolicy;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.OneToMany;
import javax.persistence.Table;
import javax.validation.constraints.NotNull;
import java.util.List;

@NamePattern("%s|name")
@Table(name = "WFMARCHIVE_FOLDERTYPE")
@Entity(name = "wfmarchive_Foldertype")
public class Foldertype extends StandardEntity {
    private static final long serialVersionUID = 4080227330170908206L;

    @NotNull
    @Column(name = "NAME", nullable = false, unique = true)
    protected String name;

    @Column(name = "DESCRIPTION")
    protected String description;

    @Composition
    @OnDelete(DeletePolicy.CASCADE)
    @OneToMany(mappedBy = "foldertype")
    protected List<FolderTypeFields> foldertypefields;

    public List<FolderTypeFields> getFoldertypefields() {
        return foldertypefields;
    }

    public void setFoldertypefields(List<FolderTypeFields> foldertypefields) {
        this.foldertypefields = foldertypefields;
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