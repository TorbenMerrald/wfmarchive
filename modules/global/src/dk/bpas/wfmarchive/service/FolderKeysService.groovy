package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.entity.KeyValueEntity
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.Organization

public interface FolderKeysService {
    String NAME = "wfmarchive_FolderKeysService";

    List<KeyValueEntity> getFolderKeys(String tenantId, Foldertype foldertype, int start, int pageSize, String keyField, String descField);

    Organization getOrganizationName(String tenant, String database, UUID id);

    Long getFolderKeysCount(String tenantId, Foldertype foldertype, String keyField, String descField);
}