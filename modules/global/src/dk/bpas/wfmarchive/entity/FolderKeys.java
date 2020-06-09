package dk.bpas.wfmarchive.entity;

import com.haulmont.chile.core.annotations.NamePattern;
import com.haulmont.cuba.core.entity.StandardEntity;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@NamePattern("%s|key")
@Table(name = "WFMARCHIVE_FOLDER_KEYS", indexes = {
        @Index(name = "IDX_WFMARCHIVE_FOLDER_KEYS_UNQ", columnList = "FOLDERTYPE_ID, KEY_", unique = true),
        @Index(name = "IDX_WFMARCHIVE_FOLDER_KEYS", columnList = "FOLDERTYPE_ID, DESCRIPTION")
})
@Entity(name = "wfmarchive_FolderKeys")
public class FolderKeys extends StandardEntity {
    private static final long serialVersionUID = 1486770495216989425L;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "FOLDERTYPE_ID")
    protected Foldertype foldertype;

    @NotNull
    @Column(name = "KEY_", nullable = false)
    protected String key;

    @Column(name = "DESCRIPTION")
    protected String description;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public Foldertype getFoldertype() {
        return foldertype;
    }

    public void setFoldertype(Foldertype foldertype) {
        this.foldertype = foldertype;
    }
}