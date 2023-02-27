package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.entity.KeyValueEntity
import dk.bpas.wfmarchive.entity.Foldertype

public interface FolderKeysService {
    String NAME = "wfmarchive_FolderKeysService";

    List<KeyValueEntity> getFolderKeys(String tenantId, Foldertype foldertype, int start, int pageSize, String keyField, String descField);

    Long getFolderKeysCount(String tenantId, Foldertype foldertype, int start, int pageSize, String keyField, String descField);
}