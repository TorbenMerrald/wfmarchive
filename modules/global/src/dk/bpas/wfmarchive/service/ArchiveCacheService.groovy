package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.DocumentType;

public interface ArchiveCacheService {
    String NAME = "wfmarchive_ArchiveCacheService";

    List<DocumentType> getDocumentType(String documentType)

    ArchivingEvents getCachedArchivingInstance(ArchivingEvents archivingEvents)

    def getCachedFolderKeys(String org, ArchivingEvents archivingEvents, String key)

    DocumentType getReloadedDocumentType(DocumentType documentType)
}