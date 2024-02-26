package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Organization;

public interface ArchiveCacheService {
    String NAME = "wfmarchive_ArchiveCacheService";

    List<DocumentType> getDocumentType(String tenant, String database, String documentType)

    ArchivingEvents getCachedArchivingInstance(String tenant, String database, ArchivingEvents archivingEvents)

    def getCachedFolderKeys(String tenant, String database, String org, ArchivingEvents archivingEvents, String key)

    def getCachedFolderKeysFake(String tenant, String database, String org, ArchivingEvents archivingEvents, String key)

    def getCachedFolderKeysPerformance(String tenant, String database, String org, ArchivingEvents archivingEvents, String key)

    DocumentType getReloadedDocumentType(String tenant, String database, DocumentType documentType)

    Organization getOrganization(String tenant, String database, String orga)
}