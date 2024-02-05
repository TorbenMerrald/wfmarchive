package dk.bpas.wfmarchive.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.UserSessionSource
import dk.bpas.wfmarchive.entity.*
import dk.bpas.wfmarchive.pojos.rest.AddDocumentResponse
import dk.bpas.wfmarchive.pojos.rest.DeleteDocumentResponse
import groovy.util.logging.Slf4j
import org.bson.Document
import org.bson.types.ObjectId
import org.springframework.http.HttpStatus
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
            restCachedService.isMapping(tenant, archive, mapping, documenttype)
            isMetaDataValidJson(metadata)

            def metaDataDocument = getMappedMetadataFields(tenant, archive, mapping, documenttype, metadata)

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

        } catch (CustomRestAPIException ex) {
            throw ex;
        }


    }

    @Override
    public String deletedocument(String tenant, String archive, String documentid) {

        try {
            archiveService.DeleteDocument(archive, documentid)

            ObjectMapper objectMapper = new ObjectMapper();
            DeleteDocumentResponse deleteDocumentResponse = new DeleteDocumentResponse();
            deleteDocumentResponse.tenant = tenant;
            deleteDocumentResponse.archive = archive;
            deleteDocumentResponse.documentid = documentid;
            deleteDocumentResponse.status = true;

            return objectMapper.writeValueAsString(deleteDocumentResponse)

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
    private Document getMappedMetadataFields(String tenant, String archive, String mapping, String documenttype, String metadata) {

        List<RestMapping> mapValid = restCachedService.getMapping(tenant, archive, mapping, documenttype)

        // The rest mapping definition to be used
        RestMapping restMapping = mapValid[0]

        String decimalFormatStr = restMapping.rest.decimalFormat.getId()
        String dateFormatStr = restMapping.rest.dateFormat.getId()

        DateTimeFormatter fDate = DateTimeFormatter.ofPattern(dateFormatStr, Locale.GERMAN)
        DecimalFormat decimalFormat = new DecimalFormat();

        DecimalFormatSymbols symbols = new DecimalFormatSymbols();

        symbols.setDecimalSeparator(decimalFormatStr.toCharacter());
        decimalFormat.setDecimalFormatSymbols(symbols);

        Document metaData = new Document()

        // Have we found a REST mapping?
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
                            throw new CustomRestAPIException("The required field <${reloadedDocumentField.name}>, which is mapped by <${restMappedField.restFields.field}> does not have any value", "Required field", HttpStatus.BAD_REQUEST)
                        }

                        switch (reloadedDocumentField.fieldtype) {
                            case FieldType.TEXT:
                                if (!restValue.isEmpty()) {
                                    metaData.put(reloadedDocumentField.name, restValue)
                                }
                                break
                            case FieldType.DOUBLE:
                                if (!restValue.isEmpty()) {

                                    try {
                                        if (decimalFormatStr.contains(".") && restValue.contains(",")) {
                                            throw new RuntimeException("Number format does not correspond")
                                        }
                                        if (decimalFormatStr.contains(",") && restValue.contains(".")) {
                                            throw new RuntimeException("Number format does not correspond")
                                        }
                                        Double number = decimalFormat.parse(restValue).toDouble()
                                        metaData.put(reloadedDocumentField.name, number)

                                    } catch (RuntimeException re) {
                                        throw new CustomRestAPIException("The numerical field <${reloadedDocumentField.name}>, which is mapped by <${restMappedField.restFields.field}> does not have a numerical value with decimal char <${decimalFormatStr}>, the value is: <${restValue.toString()}>", "Numerical field", HttpStatus.BAD_REQUEST)
                                    }

                                }
                                break
                            case FieldType.DATE:
                                // Prepare to handle date formats yyyyMMdd and yyyy-MM-dd
                                if (!restValue.isEmpty()) {
                                    try {
                                        LocalDate theDate = LocalDate.parse(restValue, fDate)
                                        metaData.put(reloadedDocumentField.name, theDate)
                                    } catch (RuntimeException re) {
                                        throw new CustomRestAPIException("The date field <${reloadedDocumentField.name}>, which is mapped by <${restMappedField.restFields.field}> does not have a date value formatted as <${dateFormatStr}>, the value is: <${restValue}>", "Date field", HttpStatus.BAD_REQUEST)
                                    }
                                }
                                break
                            default:
                                if (!restValue.isEmpty()) {
                                    metaData.put(reloadedDocumentField.name, restValue)
                                }
                                break
                        }


                    } catch (RuntimeException ex) {

                        throw ex

                    }


                } else {

                    if (reloadedDocumentField.required) {
                        throw new CustomRestAPIException("The required field <${reloadedDocumentField.name}>, is not REST mapped. Please map the field so a value can be set", "Unmapped field", HttpStatus.BAD_REQUEST)
                    }

                }
            }

        } else {
            throw new CustomRestAPIException("The specified mapping <${mapping}> was not found", "Invalid mapping", HttpStatus.BAD_REQUEST)
        }

        return metaData

    }


    /**
     * Verify that the provided JSON with metadata fields is valid. Return a detailed error message back in case of errors.
     * @param metadata JSON string with an array of fields and values.
     */

    private static ObjectMapper mapper = new ObjectMapper();

    private static void isMetaDataValidJson(String metadata) {
        try {
            mapper.readTree(metadata);
        } catch (IOException e) {
            log.error("The specified metadata is not valid JSON: " + metadata, e)
            throw new CustomRestAPIException("The specified metadata is not valid JSON. Error: ${e.getMessage()}", "Invalid JSON", HttpStatus.BAD_REQUEST);
        } catch (RuntimeException e) {
            log.error("The specified metadata is not valid JSON: " + metadata, e)
            throw e;
        }
    }
}