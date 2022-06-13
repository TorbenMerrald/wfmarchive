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
import org.bson.types.ObjectId
import org.json.HTTP
import org.springframework.beans.factory.annotation.Autowired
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
    @Inject
    ArchiveService archiveService
    @Inject
    RestCachedService restCachedService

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
    public String adddocument(String tenant, String archive, String documenttype, String mapping, File file, String fileName, String contentType, String metadata) {

        try {


            restCachedService.isTenantValid(tenant)
            restCachedService.isArchiveValid(tenant, archive)
            restCachedService.isDocumenttype(tenant, archive, documenttype)
            restCachedService.isMapping(tenant, archive, mapping)
            isMetaDataValidJson(metadata)

            def metaDataDocument = getMappedMetadataFields(tenant, archive, mapping, metadata)

            DocumentType docType = restCachedService.getDocumentType(tenant, archive, documenttype)

            ObjectId fileId = archiveService.AddDocument(tenant, archive, docType, file, fileName, contentType, metaDataDocument) as ObjectId

            ObjectMapper objectMapper = new ObjectMapper();
            AddDocumentResponse addDocumentResponse = new AddDocumentResponse();
            addDocumentResponse.tenant = tenant;
            addDocumentResponse.archive = archive;
            addDocumentResponse.documentid = fileId;
            addDocumentResponse.filename = fileName;
            addDocumentResponse.contenttype = contentType;
            addDocumentResponse.status = true;

            return objectMapper.writeValueAsString(addDocumentResponse)

        } catch (Exception ex) {
            throw ex;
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

        List<RestMapping> mapValid = restCachedService.getMapping(tenant, archive, mapping)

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
                DocumentFields reloadedDocumentField = restCachedService.getDocumentField(documentField)

                RestMappingFields restMappedField = restCachedService.getRestMappedField(tenant, restMapping, reloadedDocumentField)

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