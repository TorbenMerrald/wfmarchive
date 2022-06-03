package dk.bpas.wfmarchive.service

import com.fasterxml.jackson.core.JsonProcessingException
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
import dk.bpas.wfmarchive.entity.Mapping
import dk.bpas.wfmarchive.entity.MappingFields
import dk.bpas.wfmarchive.entity.RestMapping
import dk.bpas.wfmarchive.entity.RestMappingFields
import dk.bpas.wfmarchive.pojos.rest.AddDocumentResponse
import groovy.util.logging.Slf4j
import org.bson.Document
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

    @Override
    public String adddocument(String tenant, String archive, String documenttype, String mapping, String metadata, FileDescriptor file) {


        /*    UriComponents uriComponents = UriComponentsBuilder.fromHttpUrl(request.getRequestURL().toString())
                    .path("/{id}")
                    .buildAndExpand(entity.getId().toString());*/

        try {


            if (!isTenantValid(tenant)) {
                User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser
                throw new RestAPIException("The tenant: <${tenant}> is not valid or the user: <${currentUser.login}> has no access to the tenant", "", HttpStatus.BAD_REQUEST)
            }

            if (!isArchiveValid(tenant, archive)) {

                User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser
                throw new RestAPIException("The archive: <${archive}> in tenant: <${tenant}> is not valid or the user: <${currentUser.login}> has no access to the archive", "", HttpStatus.BAD_REQUEST)
            }

            if (!isDocumenttype(tenant, archive, documenttype)) {
                throw new RestAPIException("The documenttype ${documenttype} in the archive: ${archive} in tenant: ${tenant} does not exist", "", HttpStatus.BAD_REQUEST)
            }

            if (!isMapping(tenant, archive, mapping)) {
                throw new RestAPIException("The mapping ${mapping} in the archive: ${archive} in tenant: ${tenant} does not exist", "", HttpStatus.BAD_REQUEST)
            }

            isMetaDataValidJson(metadata)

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

    @Override
    Document getMappedMetadataFields(String tenant, RestMapping restMapping, ObjectMapper metadata) {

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

                RestMappingFields restMappedField = getRestMappedField(tenant, restMapping, documentField)

                if (restMappedField) {
                    // Mapping was found

                    def restField
                    def restValue

                    try {

                        if (!restMappedField.fixed) {

                            restField = restMappedField.restFields.field
                            restValue = result."${restField}".text()

                        } else {

                            restValue = restMappedField.fixed

                        }

                        // Gå i fejl hvis et krævet felt ikke har noget indhold
                        if (documentField.required && restValue.toString() == "") {
                            throw new RuntimeException("The required field ${documentField.name} does not have any value")
                        }

                        switch (documentField.fieldtype) {
                            case FieldType.TEXT:
                                metaData.put(documentField.name, restValue)
                                break
                            case FieldType.DOUBLE:
                                metaData.put(documentField.name, decimalFormat.parse(restValue).toDouble())
                                break
                            case FieldType.DATE:
                                // Prepare to handle date formats yyyyMMdd and yyyy-MM-dd
                                log.debug("Date value:" + restValue.toString())
                                metaData.put(documentField.name, LocalDate.parse(restValue, fDate))
                                log.debug("Date value is passed")
                                break
                            default:
                                metaData.put(documentField.name, restValue)
                                break
                        }


                    } catch (RuntimeException ex) {

                        throw new RuntimeException("Unable to parse the tag: ${restField} with value: ${restValue} for field ${documentField.name}")

                    }


                } else {

                    if (documentField.required) {
                        throw new RuntimeException("The required field ${documentField.name} does not have any value")
                    }

                }
            }

        } else {
            throw new RuntimeException("There are no mappings defined for this folderpolling")
        }

        return metaData

    }


    private RestMappingFields getRestMappedField(String tenant, RestMapping restMapping, DocumentFields documentField) {

        def list = dataManager.load(MappingFields.class)
                .query('select e from wfmarchive_MappingFields e where e.tenantId = :tenant and e.mapping = :mapping and e.documentfield = :documentfield')
                .view("mappingFields-view")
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

    private boolean isTenantValid(String tenant) {

        def tenantValid = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e where e.tenantId = :tenant')
                .parameter('tenant', tenant)
                .list()

        if (tenantValid) {
            return true
        } else {
            return false
        }

    }

    private boolean isArchiveValid(String tenant, String archive) {

        return databaseService.isDatabaseValid(tenant, archive)

    }

    private boolean isDocumenttype(String tenant, String archive, String documenttype) {

        def documentTypeValid = dataManager.load(DocumentType.class)
                .query('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database.name = :database and e.name = :documenttype')
                .parameter('tenant', tenant)
                .parameter('database', archive)
                .parameter('documenttype', documenttype)
                .list()

        if (documentTypeValid) {
            return true
        } else {
            return false
        }

    }

    private boolean isMapping(String tenant, String archive, String mapping) {
        def mapValid = dataManager.load(Mapping.class)
                .query('select e from wfmarchive_RestMapping e where e.tenantId = :tenant and e.database.name = :database and e.name = :mapping')
                .parameter('tenant', tenant)
                .parameter('database', archive)
                .parameter('mapping', mapping)
                .list()

        if (mapValid) {
            return true
        } else {
            return false
        }

    }

    private boolean isMetaDataValidJson(String metadata) {

        ObjectMapper mapper = new ObjectMapper();

        try {
            mapper.readTree(metadata);
        } catch (RuntimeException e) {
            throw e;
        }

    }
}