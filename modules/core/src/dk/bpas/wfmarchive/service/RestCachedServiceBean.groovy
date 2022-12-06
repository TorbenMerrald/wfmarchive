package dk.bpas.wfmarchive.service


import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.security.entity.User;
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.RestMapping;
import dk.bpas.wfmarchive.entity.RestMappingFields
import groovy.util.logging.Slf4j
import org.springframework.cache.annotation.Cacheable
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
@Service(RestCachedService.NAME)
public class RestCachedServiceBean implements RestCachedService {


    @Inject
    DataManager dataManager
    @Inject
    DatabaseService databaseService
    @Inject
    UserSessionSource userSessionSource
    @Inject
    ArchiveService archiveService

    /**
     * Lookup the defined document field, and see if we have a mapped field. Cache the result
     * @param tenant
     * @param restMapping
     * @param documentField
     * @return
     */


    @Cacheable(cacheNames = "restmappedfield", keyGenerator = "loggedInUserKeyGenerator")
    RestMappingFields getRestMappedField(String tenant, RestMapping restMapping, DocumentFields documentField) {

        // log.info("getRestMappedField ${restMapping.rest.name}")

        def list = dataManager.load(RestMappingFields.class)
                .query('select e from wfmarchive_RestMappingFields e where e.tenantId = :tenant and e.restMapping = :mapping and e.documentfield = :documentfield')
                .view("restMappingFields-view")
                .parameter('tenant', tenant)
                .parameter('mapping', restMapping)
                .parameter('documentfield', documentField)
                .list()

        if (list) {
            return list[0]
        } else {
            return null
        }

    }

    /**
     * Caching the result, to improve performance
     * @param documentField
     * @return
     */
    @Cacheable(cacheNames = "documentfield")
    DocumentFields getDocumentField(DocumentFields documentField) {
        log.debug("Reload documentFields")
        dataManager.reload(documentField, "documentFields-view")
    }


    /**
     * Return the mapping and cache the result
     * @param tenant
     * @param archive
     * @param mapping
     * @param documenttype
     * @return
     */
    @Cacheable(cacheNames = "restmapping", keyGenerator = "loggedInUserKeyGenerator")
    List<RestMapping> getMapping(String tenant, String archive, String mapping, String documenttype) {
        def mapValid = dataManager.load(RestMapping.class)
                .query('select e from wfmarchive_RestMapping e where e.tenantId = :tenant and e.database.name = :database and e.name = :mapping and e.documenttype.name = :documenttype')
                .view("restMapping-view")
                .parameter('tenant', tenant)
                .parameter('database', archive)
                .parameter('mapping', mapping)
                .parameter('documenttype', documenttype)
                .list()
        mapValid
    }


    /**
     * Is the tenant valid for the logged in user. Cache the result
     * @param tenant
     */
    @Cacheable(cacheNames = "tenantvalid", keyGenerator = "loggedInUserKeyGenerator")
    def isTenantValid(String tenant) {

        def tenantValid = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e where e.tenantId = :tenant')
                .parameter('tenant', tenant)
                .list()

        if (!tenantValid) {
            User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser
            throw new CustomRestAPIException("The tenant: <${tenant}> is not valid or the user: <${currentUser.login}> has no access to the tenant", "", HttpStatus.BAD_REQUEST)
        }

    }

    /**
     * Is the archive valid for the logged in user. Cache the result
     * @param tenant
     * @param archive
     */
    @Cacheable(cacheNames = "archivevalid", keyGenerator = "loggedInUserKeyGenerator")
    def isArchiveValid(String tenant, String archive) {

        log.debug("isArchiveValid")

        if (!databaseService.isDatabaseValid(tenant, archive)) {
            User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser
            throw new CustomRestAPIException("The archive: <${archive}> in tenant: <${tenant}> is not valid or the user: <${currentUser.login}> has no access to the archive", "", HttpStatus.BAD_REQUEST)
        }

    }

    /**
     * Is the mapping valid. Cache the result
     * @param tenant
     * @param archive
     * @param mapping
     * @param documenttype
     */
    @Cacheable(cacheNames = "ismapping", keyGenerator = "loggedInUserKeyGenerator")
    def isMapping(String tenant, String archive, String mapping, String documenttype) {
        def mapValid = dataManager.load(RestMapping.class)
                .query('select e from wfmarchive_RestMapping e where e.tenantId = :tenant and e.database.name = :database and e.name = :mapping and e.documenttype.name = :documenttype')
                .parameter('tenant', tenant)
                .parameter('database', archive)
                .parameter('mapping', mapping)
                .parameter('documenttype', documenttype)
                .view("restMapping-view")
                .list()

        if (!mapValid) {
            throw new CustomRestAPIException("The mapping <${mapping}> in the archive: <${archive}> in tenant: <${tenant}>, is not valid for documenttype <${documenttype}>", "", HttpStatus.BAD_REQUEST)
        }

    }


    /**
     * Is the documenttype valid. Cache the result.
     * @param tenant
     * @param archive
     * @param documenttype
     */
    @Cacheable(cacheNames = "isdocumenttype", keyGenerator = "loggedInUserKeyGenerator")
    def isDocumenttype(String tenant, String archive, String documenttype) {

        def documentTypeValid = dataManager.load(DocumentType.class)
                .query('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database.name = :database and e.name = :documenttype')
                .parameter('tenant', tenant)
                .parameter('database', archive)
                .parameter('documenttype', documenttype)
                .list()

        if (!documentTypeValid) {
            throw new CustomRestAPIException("The documenttype <${documenttype}> in the archive: <${archive}> in tenant: <${tenant}> does not exist", "", HttpStatus.BAD_REQUEST)

        } else {
            if (!documentTypeValid[0].enabled) {
                throw new CustomRestAPIException("The documenttype <${documenttype}> in the archive: <${archive}> in tenant: <${tenant}> is NOT enabled", "", HttpStatus.BAD_REQUEST)
            }
        }

    }

    @Cacheable(cacheNames = "restdocumenttype")
    DocumentType getDocumentType(String tenant, String archive, String documenttype) {
        def docTypeList = dataManager.load(DocumentType.class)
                .query("select e from wfmarchive_DocumentType e where e.tenantId=:tenant and e.database.name=:database and e.name = :doctype")
                .parameter("tenant", tenant)
                .parameter("database", archive)
                .parameter("doctype", documenttype)
                .view("documentType-view")
                .list()

        // log.info("direct lookup");

        DocumentType docType = docTypeList[0]
        docType
    }

}