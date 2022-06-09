package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.entity.Organization
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service

import javax.inject.Inject

@Service(ArchiveCacheService.NAME)
public class ArchiveCacheServiceBean implements ArchiveCacheService {


    @Inject
    DataManager dataManager

    @Cacheable(cacheNames = "config")
    List<DocumentType> getDocumentType(String documentType) {
        List<DocumentType> docTypeList = dataManager.load(DocumentType.class)
                .query("select e from wfmarchive_DocumentType e where e.name = :doctype")
                .parameter("doctype", documentType)
                .view("documentType-view")
                .list()

        return docTypeList
    }


    @Cacheable(cacheNames = "config", key = "#documentType.id")
    DocumentType getReloadedDocumentType(DocumentType documentType) {
        return dataManager.reload(documentType, "documentType-view")
    }

    @Cacheable(cacheNames = "config", key = "#archivingEvents.id")
    ArchivingEvents getCachedArchivingInstance(ArchivingEvents archivingEvents) {
        ArchivingEvents archivingEventsInstance = dataManager.reload(archivingEvents, "archivingEvents-view")
        return archivingEventsInstance
    }

    @Cacheable(cacheNames = "config", key = "{#org, #archivingEvents.id, #key}")
    def getCachedFolderKeys(String org, ArchivingEvents archivingEvents, String key) {

        Organization organization

        organization = null

        List<FolderKeys> folderKeys

        if (org) {
            List<Organization> organizationList = dataManager.load(Organization.class)
                    .query("select e from wfmarchive_Organization e where e.database = :database and e.externalkey = :org")
                    .parameter("database", archivingEvents.documenttype.database)
                    .parameter("org", org)
                    .view("organization-view")
                    .list()

            if (organizationList) {
                organization = organizationList[0]
            } else {
                throw new RuntimeException("Organization ${org} was not found - Please verify that an organization has been created")
            }

            log.info("select folderkeys med org")

            folderKeys = dataManager.load(FolderKeys.class)
                    .query("select e from wfmarchive_FolderKeys e where e.foldertype = :foldertype and e.organization = :organization and e.key = :key")
                    .parameter("foldertype", archivingEvents.foldertype)
                    .parameter("organization", organization)
                    .parameter("key", key)
                    .view("folderKeys-view")
                    .list()

        } else {

            log.info("select folderkeys uden org")

            folderKeys = dataManager.load(FolderKeys.class)
                    .query("select e from wfmarchive_FolderKeys e where e.foldertype = :foldertype and e.key = :key")
                    .parameter("foldertype", archivingEvents.foldertype)
                    .parameter("key", key)
                    .view("folderKeys-view")
                    .list()

        }

        return [folderKeys, organization]
    }


}