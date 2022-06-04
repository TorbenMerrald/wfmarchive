package dk.bpas.wfmarchive.service

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.entity.FileDescriptor
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.security.entity.User
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FieldType

import dk.bpas.wfmarchive.entity.RestMapping
import dk.bpas.wfmarchive.entity.RestMappingFields
import dk.bpas.wfmarchive.pojos.rest.AddDocumentResponse
import dk.bpas.wfmarchive.pojos.rest.MetaData
import groovy.util.logging.Slf4j
import org.bson.Document
import org.json.HTTP
import org.springframework.cache.annotation.Cacheable
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service


import javax.inject.Inject
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter


@Slf4j
@Service(RestMappingService.NAME)
public class RestMappingServiceBean implements RestMappingService {


    @Inject
    DataManager dataManager
    @Inject
    DatabaseService databaseService
    @Inject
    UserSessionSource userSessionSource

    /**
     * Called from the REST controller. Add a file to the archive with metadata fields.
     * @param tenant
     * @param archive
     * @param documenttype
     * @param mapping
     * @param metadata JSON string of fields and values
     * @param file
     * @return
     */
    @Override
    public String adddocument(String tenant, String archive, String documenttype, String mapping, String metadata, FileDescriptor file) {

        try {


            isTenantValid(tenant)
            isArchiveValid(tenant, archive)
            isDocumenttype(tenant, archive, documenttype)
            isMapping(tenant, archive, mapping)
            isMetaDataValidJson(metadata)

            def metaDataObj = getMappedMetadataFields(tenant, archive, mapping, metadata)

            ObjectMapper objectMapper = new ObjectMapper();
            AddDocumentResponse addDocumentResponse = new AddDocumentResponse();
            addDocumentResponse.tenant = tenant;
            addDocumentResponse.archive = archive;
            addDocumentResponse.documentid = "1234";
            addDocumentResponse.status = true;

            return objectMapper.writeValueAsString(addDocumentResponse)

        } catch (Exception ex) {
            throw new RestAPIException(ex.getMessage(), "An exception occurred", HttpStatus.BAD_REQUEST);
        }


    }

/**
 * The JSON contained in metadata, with an array of fields and values, are mapped to internally defined document fields.
 * An error is returned, in case of error.
 * @param tenant
 * @param archive
 * @param mapping
 * @param metadata JSON string with an array of fields and values
 * @return
 */
    private Document getMappedMetadataFields(String tenant, String archive, String mapping, String metadata) {

        List<RestMapping> mapValid = getMapping(tenant, archive, mapping)

        // The rest mapping definition to be used
        RestMapping restMapping = mapValid[0]

        String decimalFormatStr = restMapping.rest.decimalFormat.getId()
        String dateFormatStr = restMapping.rest.dateFormat.getId()

        DateTimeFormatter fDate = DateTimeFormatter.ofPattern(dateFormatStr)
        DecimalFormat decimalFormat = new DecimalFormat();

        DecimalFormatSymbols symbols = new DecimalFormatSymbols();

        symbols.setDecimalSeparator(decimalFormatStr.toCharacter());
        decimalFormat.setDecimalFormatSymbols(symbols);

        Document metaData = new Document()

        // Which restmapping to choose
        if (restMapping) {

            // Loop over all fields on this documenttype, and see if we have a mapping for that field.
            restMapping.documenttype.documentfields.each {DocumentFields documentField ->

                // Reload on this level to improve performance
                DocumentFields reloadedDocumentField = getDocumentField(documentField)

                RestMappingFields restMappedField = getRestMappedField(tenant, restMapping, reloadedDocumentField)

                if (restMappedField) {
                    // Mapping was found

                    def restField
                    def restValue

                    try {

                        if (!restMappedField.fixed) {

                            restField = restMappedField.restFields.field

                            ObjectMapper mapper = new ObjectMapper();
                            JsonNode result = mapper.readTree(metadata);

                            // See https://mkyong.com/java/jackson-tree-model-example/
                            restValue = result.path("${restField}").asText()

                        } else {

                            restValue = restMappedField.fixed

                        }

                        // Gå i fejl hvis et krævet felt ikke har noget indhold
                        if (reloadedDocumentField.required && restValue.toString() == "") {
                            throw new RestAPIException("The required field <${reloadedDocumentField.name}>, which is mapped by <${restMappedField.restFields.field}> does not have any value", "Required field", HttpStatus.BAD_REQUEST)
                        }

                        switch (reloadedDocumentField.fieldtype) {
                            case FieldType.TEXT:
                                metaData.put(reloadedDocumentField.name, restValue)
                                break
                            case FieldType.DOUBLE:
                                metaData.put(reloadedDocumentField.name, decimalFormat.parse(restValue).toDouble())
                                break
                            case FieldType.DATE:
                                // Prepare to handle date formats yyyyMMdd and yyyy-MM-dd
                                log.debug("Date value:" + restValue.toString())
                                metaData.put(reloadedDocumentField.name, LocalDate.parse(restValue, fDate))
                                log.debug("Date value is passed")
                                break
                            default:
                                metaData.put(reloadedDocumentField.name, restValue)
                                break
                        }


                    } catch (RuntimeException ex) {

                        throw new RestAPIException("Unable to parse the metadata field: <${restField}> with value: <${restValue}> for the field <${reloadedDocumentField.name}>", "Parsing error", HttpStatus.BAD_REQUEST)

                    }


                } else {

                    if (reloadedDocumentField.required) {
                        throw new RestAPIException("The required field <${reloadedDocumentField.name}>, is not REST mapped. Please map the field so a value can be set", "Unmapped field", HttpStatus.BAD_REQUEST)
                    }

                }
            }

        } else {
            throw new RestAPIException("The specified mapping <${mapping}> was not found", "Invalid mapping", HttpStatus.BAD_REQUEST)
        }

        return metaData

    }

    /**
     * Caching the result, to improve performance
     * @param documentField
     * @return
     */
    @Cacheable("config")
    public DocumentFields getDocumentField(DocumentFields documentField) {
        dataManager.reload(documentField, "documentFields-view")
    }

    /**
     * Return the mapping and cache the result
     * @param tenant
     * @param archive
     * @param mapping
     * @return
     */
    @Cacheable(cacheNames = "config", keyGenerator = "loggedInUserKeyGenerator")
    List<RestMapping> getMapping(String tenant, String archive, String mapping) {
        def mapValid = dataManager.load(RestMapping.class)
                .query('select e from wfmarchive_RestMapping e where e.tenantId = :tenant and e.database.name = :database and e.name = :mapping')
                .view("restMapping-view")
                .parameter('tenant', tenant)
                .parameter('database', archive)
                .parameter('mapping', mapping)
                .list()
        mapValid
    }

/**
 * Lookup the defined document field, and see if we have a mapped field. Cache the result
 * @param tenant
 * @param restMapping
 * @param documentField
 * @return
 */
    @Cacheable(cacheNames = "config", keyGenerator = "loggedInUserKeyGenerator")
    public RestMappingFields getRestMappedField(String tenant, RestMapping restMapping, DocumentFields documentField) {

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
     * Is the tenant valid for the logged in user. Cache the result
     * @param tenant
     */
    @Cacheable(cacheNames = "config", keyGenerator = "loggedInUserKeyGenerator")
    def isTenantValid(String tenant) {

        def tenantValid = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e where e.tenantId = :tenant')
                .parameter('tenant', tenant)
                .list()

        if (!tenantValid) {
            User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser
            throw new RestAPIException("The tenant: <${tenant}> is not valid or the user: <${currentUser.login}> has no access to the tenant", "", HttpStatus.BAD_REQUEST)
        }

    }

    /**
     * Is the archive valid for the logged in user. Cache the result
     * @param tenant
     * @param archive
     */
    @Cacheable(cacheNames = "config", keyGenerator = "loggedInUserKeyGenerator")
    def isArchiveValid(String tenant, String archive) {

        if (!databaseService.isDatabaseValid(tenant, archive)) {
            User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser
            throw new RestAPIException("The archive: <${archive}> in tenant: <${tenant}> is not valid or the user: <${currentUser.login}> has no access to the archive", "", HttpStatus.BAD_REQUEST)
        }

    }

    /**
     * Is the documenttype valid. Cache the result.
     * @param tenant
     * @param archive
     * @param documenttype
     */
    @Cacheable(cacheNames = "config", keyGenerator = "loggedInUserKeyGenerator")
    def isDocumenttype(String tenant, String archive, String documenttype) {

        def documentTypeValid = dataManager.load(DocumentType.class)
                .query('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database.name = :database and e.name = :documenttype')
                .parameter('tenant', tenant)
                .parameter('database', archive)
                .parameter('documenttype', documenttype)
                .list()

        if (!documentTypeValid) {
            throw new RestAPIException("The documenttype <${documenttype}> in the archive: <${archive}> in tenant: <${tenant}> does not exist", "", HttpStatus.BAD_REQUEST)

        } else {
            if (!documentTypeValid[0].enabled) {
                throw new RestAPIException("The documenttype <${documenttype}> in the archive: <${archive}> in tenant: <${tenant}> is NOT enabled", "", HttpStatus.BAD_REQUEST)
            }
        }

    }

    /**
     * Is the mapping valid. Cache the result
     * @param tenant
     * @param archive
     * @param mapping
     */
    @Cacheable(cacheNames = "config", keyGenerator = "loggedInUserKeyGenerator")
    def isMapping(String tenant, String archive, String mapping) {
        def mapValid = dataManager.load(RestMapping.class)
                .query('select e from wfmarchive_RestMapping e where e.tenantId = :tenant and e.database.name = :database and e.name = :mapping')
                .parameter('tenant', tenant)
                .parameter('database', archive)
                .parameter('mapping', mapping)
                .list()

        if (!mapValid) {
            throw new RestAPIException("The mapping <${mapping}> in the archive: <${archive}> in tenant: <${tenant}> does not exist", "", HttpStatus.BAD_REQUEST)
        }

    }

    /**
     * Verify that the provided JSON with metadata fields is valid. Return a detailed error message back in case of errors.
     * @param metadata JSON string with an array of fields and values.
     */
    private static void isMetaDataValidJson(String metadata) {

        ObjectMapper mapper = new ObjectMapper();

        try {
            mapper.readTree(metadata);
        } catch (RuntimeException e) {
            throw e;
        }

    }
}