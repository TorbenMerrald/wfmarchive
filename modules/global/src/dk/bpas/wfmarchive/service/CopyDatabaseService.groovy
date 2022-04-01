package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.CommitContext
import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.Organization;

public interface CopyDatabaseService {
    String NAME = "wfmarchive_CopyDatabaseService";

    def CopyDatabase(String fromTenantId, String fromDatabaseName, String toTenantId, String toDatabaseName)


}