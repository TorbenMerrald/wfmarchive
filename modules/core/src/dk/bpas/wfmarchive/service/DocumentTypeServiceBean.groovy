package dk.bpas.wfmarchive.service


import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.CommitContext
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.security.app.Authentication
import com.haulmont.cuba.security.entity.Role
import com.haulmont.cuba.security.entity.User
import dk.bpas.wfmarchive.entity.*
import groovy.util.logging.Slf4j
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
@Service(DocumentTypeService.NAME)
public class DocumentTypeServiceBean implements DocumentTypeService {


    @Inject
    private Metadata metadata;
    @Inject
    DataManager dataManager
    @Inject
    Authentication authentication
    @Inject
    Persistence persistence
    @Inject
    UserSessionSource userSessionSource
    @Inject
    TenantProvider tenantProvider
    @Inject
    DatabaseService databaseService
    @Inject
    CacheManager cacheManager


    def CopyDocumentType(DocumentType documentType) {

        try {

            DocumentType documentTypeCopy = metadata.getTools().copy(documentType)

            documentTypeCopy.setId(UUID.randomUUID())
            documentTypeCopy.setName("Copy of " + documentType.name)
            documentTypeCopy.setEnabled(false)

            CommitContext cc = new CommitContext()
            cc.addInstanceToCommit(documentTypeCopy)

            // Copy all fields on the documentType
            def listDocumentfields = dataManager.load(DocumentFields.class)
                    .query('select e from wfmarchive_DocumentFields e where e.documenttype = :documenttype')
                    .parameter("documenttype", documentType)
                    .list()

            listDocumentfields.each {DocumentFields documentFields ->

                DocumentFields documentFieldsCopy = metadata.getTools().copy(documentFields)
                documentFieldsCopy.setId(UUID.randomUUID())
                documentFieldsCopy.setDocumenttype(documentTypeCopy)
                cc.addInstanceToCommit(documentFieldsCopy)

            }

            /*    // Copy all archivingevent on the documenttype
                def listArchivingEvents = dataManager.load(ArchivingEvents.class)
                        .query('select e from wfmarchive_ArchivingEvents e where e.documenttype = :documenttype')
                        .view("archivingEvents-view")
                        .parameter("documenttype", documentType)
                        .list()

                listArchivingEvents.each { ArchivingEvents archivingEvents ->

                    ArchivingEvents archivingEventsCopy = metadata.getTools().copy(archivingEvents)
                    archivingEventsCopy.setId(UUID.randomUUID())
                    archivingEventsCopy.setDocumenttype(documentTypeCopy)

                    String keyFieldName = archivingEvents.getKeyfield().name
                    List<DocumentFields> listkeyfield = GetNewDocumentField(documentTypeCopy, keyFieldName)

                    archivingEventsCopy.setKeyfield(listkeyfield.first())

                    String descFieldName = archivingEvents.getDescfield().name
                    List<DocumentFields> listdescfield = GetNewDocumentField(documentTypeCopy, descFieldName)

                    archivingEventsCopy.setDescfield(listdescfield.first())

                    String orgFieldName = archivingEvents.getOrgfield().name
                    List<DocumentFields> listorgfield = GetNewDocumentField(documentTypeCopy, orgFieldName)

                    archivingEventsCopy.setOrgfield(listorgfield.first()
                    )
                    cc.addInstanceToCommit(archivingEventsCopy)

                }*/



            dataManager.commit(cc)
            dataManager.reload(documentTypeCopy, "documentType-view")

            return true


        } catch (Exception e) {

            throw e

        }


    }


    def CreateRestMapping(DocumentType documentType) {

        try {

            def restList = dataManager.load(Rest.class)
                    .query('select e from wfmarchive_Rest e where e.database = :database and e.name = :name')
                    .parameter("database", documentType.database)
                    .parameter("name", documentType.name)
                    .list()

            if (restList) {

                throw new RuntimeException("Default rest mapping already exists")

            } else {

                Rest newRest = metadata.create(Rest.class)
                newRest.tenantId = documentType.tenantId
                newRest.database = documentType.database
                newRest.name = documentType.name
                newRest.description = "Default rest definition for: " + documentType.name
                newRest.decimalFormat = DecimalFormatEnum.PUNKTUM
                newRest.dateFormat = DateFormatEnum.YYYYMMDD

                CommitContext cc = new CommitContext()
                cc.addInstanceToCommit(newRest)

                RestMapping newRestMapping = metadata.create(RestMapping.class)
                newRestMapping.tenantId = documentType.tenantId
                newRestMapping.database = documentType.database
                newRestMapping.name = documentType.name
                newRestMapping.description = "Default rest mapping for: " + documentType.name
                newRestMapping.rest = newRest
                newRestMapping.documenttype = documentType

                cc.addInstanceToCommit(newRestMapping)


                // Copy all fields on the documentType
                def listDocumentfields = dataManager.load(DocumentFields.class)
                        .query('select e from wfmarchive_DocumentFields e where e.documenttype = :documenttype')
                        .parameter("documenttype", documentType)
                        .list()

                listDocumentfields.each {DocumentFields documentFields ->

                    RestFields restFields = metadata.create(RestFields.class)
                    restFields.tenantId = documentFields.tenantId
                    restFields.rest = newRest
                    restFields.field = documentFields.name

                    cc.addInstanceToCommit(restFields)

                    RestMappingFields restMappingFields = metadata.create(RestMappingFields.class)
                    restMappingFields.tenantId = documentFields.tenantId
                    restMappingFields.restMapping = newRestMapping
                    restMappingFields.restFields = restFields
                    restMappingFields.documentfield = documentFields

                    cc.addInstanceToCommit(restMappingFields)

                }

                dataManager.commit(cc)

                return true

            }


        } catch (Exception e) {

            throw e

        }


    }

    def List<DocumentFields> GetNewDocumentField(DocumentType documentTypeCopy, String keyFieldName) {
        def listkeyfield = dataManager.load(DocumentFields.class)
                .query('select e from wfmarchive_DocumentFields e where e.documenttype = :documenttype and e.name = :name')
                .view("documentFields-view")
                .parameter("documenttype", documentTypeCopy)
                .parameter("name", keyFieldName)
                .list()
        return listkeyfield
    }

    @Cacheable(value = "isDocumentTypeSecured", key = "{#tenantId, #databaseName, #documentType}")
    def isDocumentTypeSecured(String tenantId, String databaseName, String documentType) {

        log.info("isDocumentTypeSecured: ${tenantId} ${databaseName} ${documentType}")
        // log.info("The cache manager being used is: " + cacheManager.getClass().getName());

        def documentTypeSecured = dataManager.load(DocumentType.class)
                .query('select e.enabled from wfmarchive_DocumentType e where e.tenantId = :tenantId and e.database.name = :databaseName and e.name = :documentType and e.secured=true')
                .parameter("tenantId", tenantId)
                .parameter("databaseName", databaseName)
                .parameter("documentType", documentType)
                .list()

        return documentTypeSecured.size() > 0

    }

    @Cacheable(value = "isUserAccessToDocumentType", keyGenerator = "loggedInUserKeyGenerator")
    def isUserAccessToDocumentType(String tenantId, String databaseName, String documentType) {
        // log.info("isDocumentTypeSecured: ${tenantId} ${databaseName} ${documentType}")
        authentication.begin()

        def tx = persistence.createTransaction()
        try {
            def em = persistence.getEntityManager()

            // Get the current user, so that we only retrieve databases which this user has access to
            User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser
            String currentUsername = currentUser.getLogin()
            log.info("Current User: ${currentUsername}")

            def currentUserHasSpecificRole = {roleName ->
                currentUser.userRoles.any {
                    it.roleName == roleName
                }
            }

            def isGlobalUserAdmin = currentUserHasSpecificRole("system-full-access")
            if (isGlobalUserAdmin)
                log.info("The user: ${currentUsername} is member of the system-full-access role")

            def isTenantUserAdmin = currentUserHasSpecificRole("TenantAdministrator")
            if (isTenantUserAdmin)
                log.info("The user: ${currentUsername} is member of the TenantAdministrator role")

            log.info("TenantId for current user: ${tenantProvider.getCurrentUserTenantId()}")

            if (isGlobalUserAdmin || isTenantUserAdmin) {
                log.info("We are logged in using the admin user: ${currentUsername}, they have global access to documenttypes")
                return true
            }

            log.info("This is an ordinary user: ${currentUsername}, only retrieve databases which the current user has access to")
            def query = em.createQuery('SELECT DISTINCT d FROM sec$UserRole ur, sec$Role r, wfmarchive_DocumentTypeAccessRole ar, wfmarchive_DocumentType d WHERE  ur.user=:currentUser and ur.role.id=r.id AND r.id=ar.role.id AND ar.documenttype.id=d.id AND d.name=:currentDocumentType', DocumentType.class)
            query.setParameter("currentUser", currentUser)
            query.setParameter("currentDocumentType", documentType)
            def resultList = query.getResultList()
            return resultList.size() > 0
        } catch (Exception ex) {
            throw ex
        } finally {
            tx.end()
            authentication.end()
        }
    }


    @Override
    def createDocumentTypeRole(DocumentType documentType) {

        authentication.begin()

        Transaction tx = persistence.createTransaction()

        try {
            // Forbindelse til CUBA
            EntityManager em = persistence.getEntityManager()

            def roleName = documentType.getTenantId().toLowerCase() + "_" + documentType.getDatabase().name.toUpperCase() + "_" + documentType.name.toUpperCase() + "_access"

            Query query = em.createQuery('select e from sec$Role e where e.sysTenantId=:tenant and e.name=:name', Role.class)
            query.setParameter("tenant", documentType.getTenantId())
            query.setParameter("name", roleName)

            def existRole = query.getFirstResult()
            if (existRole) {
                log.info("Role ${roleName} already exists")
                createDocumentTypeAccess(em, documentType.tenantId, documentType, existRole, roleName)
            } else {
                log.info("Role ${roleName} does not exist - create it")
                Role role = metadata.create(Role.class)
                role.setSecurityScope("GENERIC_UI")
                role.sysTenantId = documentType.getTenantId()
                role.name = roleName
                role.description = "Access to documenttype ${documentType.name} in tenant ${documentType.getTenantId()}, database ${documentType.getDatabase().name}"
                createDocumentTypeAccess(em, documentType.tenantId, documentType, role, roleName)
            }
            tx.commit()
        } catch (Exception ex) {
            log.error("Error creating documenttype role", ex)
            throw ex
        } finally {
            tx.end()
            authentication.end()
        }


    }

    private def createDocumentTypeAccess(EntityManager em, String tenant, DocumentType documentType, Role role, String roleName) {
        Query accessQuery = em.createQuery('select e from wfmarchive_DocumentTypeAccessRole e where e.tenantId=:tenant and e.documenttype=:documenttype and e.role=:role', DocumentTypeAccessRole.class)
        accessQuery.setParameter("tenant", tenant)
        accessQuery.setParameter("documenttype", documentType)
        accessQuery.setParameter("role", role)
        em.persist(role)

        def existAccessRole = accessQuery.getFirstResult()
        if (existAccessRole) {
            log.info("Access role ${roleName} already exists")
        } else {
            log.info("Access role ${roleName} does not exist - create it")
            DocumentTypeAccessRole accessRole = metadata.create(DocumentTypeAccessRole.class)
            accessRole.tenantId = tenant
            accessRole.documenttype = documentType
            accessRole.role = role
            em.persist(accessRole)
        }
    }

}