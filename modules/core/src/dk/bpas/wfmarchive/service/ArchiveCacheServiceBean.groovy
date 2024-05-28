package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.DataManager
import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.entity.Organization
import groovy.util.logging.Slf4j
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
@Service(ArchiveCacheService.NAME)
public class ArchiveCacheServiceBean implements ArchiveCacheService {

    @Inject
    private Persistence persistence

    @Inject
    DataManager dataManager

    @Cacheable(cacheNames = "documenttypestring")
    List<DocumentType> getDocumentType(String tenant, String database, String documentType) {
        List<DocumentType> docTypeList = dataManager.load(DocumentType.class)
                .query("select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database.name = :database and e.name = :doctype")
                .parameter("tenant", tenant)
                .parameter("database", database)
                .parameter("doctype", documentType)
                .view("documentType-view")
                .list()

        return docTypeList
    }


    @Cacheable(cacheNames = "documenttypeobj")
    DocumentType getReloadedDocumentType(String tenant, String database, DocumentType documentType) {
        //  log.info("***")
        return dataManager.reload(documentType, "documentType-view")
    }

    @Cacheable(cacheNames = "organizationinstance")
    Organization getOrganization(String tenant, String database, String orga) {

        log.info("Looking up organization for ${tenant}, ${database}, ${orga}")

        if (orga) {
            List<Organization> organizationList = dataManager.load(Organization.class)
                    .query("select e from wfmarchive_Organization e where e.tenantId = :tenant and e.database.name=:database and e.externalkey = :orga")
                    .parameter("tenant", tenant)
                    .parameter("database", database)
                    .parameter("orga", orga.trim())
                    .view("organization-view")
                    .list()

            if (organizationList) {
                log.info("Returning first organization")
                return organizationList[0]
            } else {
                log.info("No organization !!")
                return null
            }

        } else {
            return null
        }


    }

    @Cacheable(cacheNames = "archivinginstance")
    ArchivingEvents getCachedArchivingInstance(String tenant, String database, ArchivingEvents archivingEvents) {
        ArchivingEvents archivingEventsInstance = dataManager.reload(archivingEvents, "archivingEvents-view")
        return archivingEventsInstance
    }

    // TODO Når der ikke returneres noget fra denne rutine, og man så umiddelbart efter opretter nøglen, så returnerer cachen ikke noget
    // TODO skal vi manuelt oprette noget i cachen umiddelbart efter ?
    //  @Cacheable(cacheNames = "folderkeys")
    def getCachedFolderKeys(String tenant, String database, String org, ArchivingEvents archivingEvents, String key) {

        Organization organization

        organization = null

        List<FolderKeys> folderKeys

        if (org) {
            List<Organization> organizationList = dataManager.load(Organization.class)
                    .query("select e from wfmarchive_Organization e where e.tenantId = :tenant and e.database = :database and e.externalkey = :org")
                    .parameter("tenant", tenant)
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
                    .query("select e from wfmarchive_FolderKeys e where e.tenantId = :tenant and  e.foldertype = :foldertype and e.organization = :organization and e.key = :key")
                    .parameter("tenant", tenant)
                    .parameter("foldertype", archivingEvents.foldertype)
                    .parameter("organization", organization)
                    .parameter("key", key)
                    .view("folderKeys-view")
                    .list()

        } else {

            log.info("select folderkeys uden org - ${tenant}, ${archivingEvents.foldertype.name}, ${key}")

            long startTime = System.currentTimeMillis()

            folderKeys = dataManager.load(FolderKeys.class)
                    .query("select e from wfmarchive_FolderKeys e where e.tenantId = :tenant and e.organization = :organization and e.foldertype = :foldertype and e.key = :key order by e.tenantId, e.organization, e.foldertype, e.key")
                    .parameter("tenant", tenant)
                    .parameter("organization", null)
                    .parameter("foldertype", archivingEvents.foldertype)
                    .parameter("key", key)
            //   .view("folderKeysNoOrg-view")
                    .list()

            long endtime = System.currentTimeMillis()
            long timeelapsed = endtime - startTime

            log.info("finished select folderkeys uden org - returned rows: ${folderKeys.size().toString()} - elapsed ${timeelapsed.toString()}")

        }

        return [folderKeys, organization]
    }

    // TODO Vi snyder og returnerer bare null
    def getCachedFolderKeysFake(String tenant, String database, String org, ArchivingEvents archivingEvents, String key) {

        Organization organization

        organization = null

        List<FolderKeys> folderKeys

        return [folderKeys, organization]
    }


    // Undlad at bruge cache på denne metode
    def getCachedFolderKeysPerformance(String tenant, String database, String org, ArchivingEvents archivingEvents, String key) {

        Transaction tx = persistence.createTransaction()
        EntityManager em = persistence.getEntityManager()

        Organization organization

        organization = null

        List<FolderKeys> folderKeys

        if (org) {
            List<Organization> organizationList = dataManager.load(Organization.class)
                    .query("select e from wfmarchive_Organization e where e.tenantId = :tenant and e.database = :database and e.externalkey = :org")
                    .parameter("tenant", tenant)
                    .parameter("database", archivingEvents.documenttype.database)
                    .parameter("org", org)
                    .view("organization-view")
                    .list()

            if (organizationList) {
                organization = organizationList[0]
            } else {
                throw new RuntimeException("Organization ${org} was not found - Please verify that an organization has been created")
            }

            log.debug("select folderkeys med org")

            folderKeys = dataManager.load(FolderKeys.class)
                    .query("select e from wfmarchive_FolderKeys e where e.tenantId = :tenant and  e.foldertype = :foldertype and e.organization = :organization and e.key = :key")
                    .parameter("tenant", tenant)
                    .parameter("foldertype", archivingEvents.foldertype)
                    .parameter("organization", organization)
                    .parameter("key", key)
                    .view("folderKeys-view")
                    .list()

        } else {

            log.debug("select folderkeys uden org - ${tenant}, ${archivingEvents.foldertype.name}, ${key}")

            long startTime = System.currentTimeMillis()

            Query query = em.createNativeQuery("select * from WFMARCHIVE_FOLDER_KEYS e where e.TENANT_ID = ?1 and  (e.ORGANIZATION_ID is null or e.ORGANIZATION_ID = ?2) and e.FOLDERTYPE_ID = ?3 and e.KEY_ = ?4", FolderKeys.class)
            query.setParameter(1, tenant)
            query.setParameter(2, null)
            query.setParameter(3, archivingEvents.foldertype.id.toString())
            query.setParameter(4, key)
            folderKeys = query.getResultList()

            long endtime = System.currentTimeMillis()
            long timeelapsed = endtime - startTime

            log.debug("finished select folderkeys uden org - returned rows: ${folderKeys.size().toString()} - elapsed ${timeelapsed.toString()}")

        }

        tx.commit()

        return [folderKeys, organization]
    }


}