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
    @Inject
    MongoService mongoService

    /**
     * Adds a file with metadata to the archive.
     * This method is invoked by the REST controller and performs various validation checks before adding the document.
     *
     * @param tenant The identifier for the tenant accessing the storage.
     * @param archive The name of the archive where the file will be stored.
     * @param documenttype The type of document being added.
     * @param mapping The metadata mapping configuration used for this document type.
     * @param file The file object to be added to the archive.
     * @param fileName The name of the file being added.
     * @param contentType The MIME type of the provided file.
     * @param metadata A JSON string representing key-value pairs of metadata.
     * @return A JSON response containing details about the added document.
     * @throws CustomRestAPIException If any validation or processing errors occur.
     */
    @Override
    public String adddocument(String tenant, String archive, String documenttype, String mapping, File file, String fileName, String contentType, String metadata) {
        try {
            // Validate that the provided tenant exists and is active in the system
            restCachedService.isTenantValid(tenant);

            // Confirm that the specified archive exists for the given tenant
            restCachedService.isArchiveValid(tenant, archive);

            // Ensure the provided document type is valid for the given tenant and archive
            restCachedService.isDocumenttype(tenant, archive, documenttype);

            // Validate the metadata mapping for the given document type
            restCachedService.isMapping(tenant, archive, mapping, documenttype);

            // Check that the provided metadata is a valid JSON string
            isMetaDataValidJson(metadata);

            // Get and map metadata fields to their corresponding values based on the tenant, archive, and mapping
            def metaDataDocument = getMappedMetadataFields(tenant, archive, mapping, documenttype, metadata);

            // Fetch the DocumentType entity that defines the schema and rules for the given document type
            DocumentType docType = restCachedService.getDocumentType(tenant, archive, documenttype);

            // Add the document to the archive and retrieve the generated ObjectId for the stored file
            ObjectId fileId = archiveService.AddDocument(tenant, archive, docType, file, fileName, contentType, metaDataDocument) as ObjectId;

            // Prepare the response object with details of the added document
            ObjectMapper objectMapper = new ObjectMapper();
            AddDocumentResponse addDocumentResponse = new AddDocumentResponse();
            addDocumentResponse.tenant = tenant;
            addDocumentResponse.archive = archive;
            addDocumentResponse.documentid = fileId; // Unique identifier for the uploaded file
            addDocumentResponse.filename = fileName;
            addDocumentResponse.contenttype = contentType;
            addDocumentResponse.status = true; // Indicate successful addition of the document

            // Serialize the response object into a JSON string and return it
            return objectMapper.writeValueAsString(addDocumentResponse);
        } catch (CustomRestAPIException ex) {
            // Re-throw any specific exceptions encountered during validation or processing
            throw ex;
        }
    }

    /**
     * Deletes a document from the archive.
     * This method is invoked by the REST controller and performs the deletion process for the specified document.
     *
     * @param tenant The identifier for the tenant requesting the deletion.
     * @param archive The name of the archive from which the document needs to be removed.
     * @param documentid The unique identifier of the document to be deleted.
     * @return A JSON response containing details about the deleted document and the operation status.
     * @throws Exception If any error occurs during the deletion process.
     */
    @Override
    public String deletedocument(String tenant, String archive, String documentid) {

        try {

            // Validate that the provided tenant exists and is active in the system
            restCachedService.isTenantValid(tenant);

            // Confirm that the specified archive exists for the given tenant
            restCachedService.isArchiveValid(tenant, archive);

            // Perform the document deletion for the specified archive and document ID
            archiveService.DeleteDocument(archive, documentid);

            // Prepare the response object with details of the deleted document
            ObjectMapper objectMapper = new ObjectMapper();
            DeleteDocumentResponse deleteDocumentResponse = new DeleteDocumentResponse();

            // Populate the response fields with the deletion metadata
            deleteDocumentResponse.tenant = tenant;           // The tenant responsible for the request
            deleteDocumentResponse.archive = archive;         // The archive the document belonged to
            deleteDocumentResponse.documentid = documentid;   // The unique identifier of the deleted document
            deleteDocumentResponse.status = true;             // Indicate successful document deletion

            // Serialize the response object into a JSON string and return it
            return objectMapper.writeValueAsString(deleteDocumentResponse);

        } catch (Exception ex) {
            // Re-throw any exception encountered during the deletion process
            throw ex;
        }
    }


/**
 * Maps metadata provided as JSON to internally defined document fields based on the provided mapping configuration.
 * This method handles various field types (TEXT, DOUBLE, DATE) and validates them based on the configured rest mapping definitions.
 * Throws relevant exceptions for required fields or invalid values when errors occur.
 *
 * @param tenant The identifier for the tenant under which the mapping is defined.
 * @param archive The archive containing the mapping configuration.
 * @param mapping The rest mapping name to be used for mapping fields from metadata.
 * @param documenttype The document type for which fields are being mapped.
 * @param metadata A JSON string containing an array of fields and their respective values. The fields of this JSON
 *                 must correspond to the fields defined in the mapping configuration.
 * @return A {@code Document} object containing the mapped metadata fields and their values.
 *
 * @throws CustomRestAPIException if:
 *         - The required mapping is not found.
 *         - A required field is not mapped in the REST configuration.
 *         - A required field does not have any value in the metadata.
 *         - A field value does not satisfy the expected format for its type (e.g., invalid numbers or date formats).
 * @throws RuntimeException for unexpected runtime errors during processing.
 */
    private Document getMappedMetadataFields(String tenant, String archive, String mapping, String documenttype, String metadata) {
        // Retrieve the list of mapping definitions for the specified tenant, archive, mapping, and document type
        List<RestMapping> mapValid = restCachedService.getMapping(tenant, archive, mapping, documenttype)

        // Select the first mapping definition to use for transformation
        RestMapping restMapping = mapValid[0]

        // Retrieve the decimal and date format defined in the selected mapping
        String decimalFormatStr = restMapping.rest.decimalFormat.getId()
        String dateFormatStr = restMapping.rest.dateFormat.getId()

        // Initialize date and decimal formatters as per the mapping configuration
        DateTimeFormatter fDate = DateTimeFormatter.ofPattern(dateFormatStr, Locale.GERMAN)
        DecimalFormat decimalFormat = new DecimalFormat();
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(decimalFormatStr.toCharacter());
        decimalFormat.setDecimalFormatSymbols(symbols);

        // Initialize the Document object to store mapped metadata fields
        Document metaData = new Document()

        // Verify if a valid REST mapping exists
        if (restMapping) {
            // Loop through all document fields for the specified document type
            restMapping.documenttype.documentfields.each {DocumentFields documentField ->
                // Reload the document field for better performance
                DocumentFields reloadedDocumentField = restCachedService.getDocumentField(documentField)

                // Retrieve the REST mapping field for the current document field
                RestMappingFields restMappedField = restCachedService.getRestMappedField(tenant, restMapping, reloadedDocumentField)

                if (restMappedField) {
                    // If a mapping exists, initialize variables to hold field and value
                    def restField
                    def restValue

                    try {
                        if (!restMappedField.fixed) {
                            // If not a fixed value, extract the corresponding value from the metadata JSON
                            restField = restMappedField.restFields.field
                            ObjectMapper mapper = new ObjectMapper();
                            JsonNode result = mapper.readTree(metadata);

                            // Fetch the value of the mapped field from metadata
                            restValue = result.path("${restField}").asText()
                        } else {
                            // Use the fixed value if defined
                            restValue = restMappedField.fixed
                        }

                        // Throw an error if a required field has no value
                        if (reloadedDocumentField.required && restValue.toString() == "") {
                            throw new CustomRestAPIException("The required field <${reloadedDocumentField.name}>, which is mapped by <${restMappedField.restFields.field}> does not have any value",
                                    "Required field", HttpStatus.BAD_REQUEST)
                        }

                        // Handle the field value based on its type
                        switch (reloadedDocumentField.fieldtype) {
                            case FieldType.TEXT:
                                // For TEXT fields, add the non-empty value to the Document
                                if (!restValue.isEmpty()) {
                                    metaData.put(reloadedDocumentField.name, restValue)
                                }
                                break
                            case FieldType.DOUBLE:
                                // For DOUBLE fields, validate and parse the numerical value
                                if (!restValue.isEmpty()) {
                                    try {
                                        // Ensure the decimal format in metadata matches the expected format
                                        if (decimalFormatStr.contains(".") && restValue.contains(",")) {
                                            throw new RuntimeException("Number format does not correspond")
                                        }
                                        if (decimalFormatStr.contains(",") && restValue.contains(".")) {
                                            throw new RuntimeException("Number format does not correspond")
                                        }
                                        Double number = decimalFormat.parse(restValue).toDouble()
                                        metaData.put(reloadedDocumentField.name, number)
                                    } catch (RuntimeException re) {
                                        throw new CustomRestAPIException("The numerical field <${reloadedDocumentField.name}>, which is mapped by <${restMappedField.restFields.field}> does not have a numerical value with decimal char <${decimalFormatStr}>, the value is: <${restValue.toString()}>",
                                                "Numerical field", HttpStatus.BAD_REQUEST)
                                    }
                                }
                                break
                            case FieldType.DATE:
                                // For DATE fields, validate and parse the date value
                                if (!restValue.isEmpty()) {
                                    try {
                                        LocalDate theDate = LocalDate.parse(restValue, fDate)
                                        metaData.put(reloadedDocumentField.name, theDate)
                                    } catch (RuntimeException re) {
                                        throw new CustomRestAPIException("The date field <${reloadedDocumentField.name}>, which is mapped by <${restMappedField.restFields.field}> does not have a date value formatted as <${dateFormatStr}>, the value is: <${restValue}>",
                                                "Date field", HttpStatus.BAD_REQUEST)
                                    }
                                }
                                break
                            default:
                                // Add the value for other field types if it is not empty
                                if (!restValue.isEmpty()) {
                                    metaData.put(reloadedDocumentField.name, restValue)
                                }
                                break
                        }

                    } catch (RuntimeException ex) {
                        // Re-throw the exception for unexpected errors
                        throw ex
                    }

                } else {
                    // If a required field is not mapped, throw an error
                    if (reloadedDocumentField.required) {
                        throw new CustomRestAPIException("The required field <${reloadedDocumentField.name}>, is not REST mapped. Please map the field so a value can be set",
                                "Unmapped field", HttpStatus.BAD_REQUEST)
                    }
                }
            }
        } else {
            // Throw an error if the mapping is not found
            throw new CustomRestAPIException("The specified mapping <${mapping}> was not found", "Invalid mapping", HttpStatus.BAD_REQUEST)
        }

        return metaData
    }

/**
 * Verify that the provided JSON string with metadata fields is valid.
 * If the metadata is invalid, it logs an error and throws an exception with a detailed message.
 *
 * @param metadata JSON string with an array of fields and values to be validated.
 * @throws CustomRestAPIException if the JSON is invalid and cannot be parsed.
 * @throws RuntimeException for any other runtime errors encountered during validation.
 */
    private static ObjectMapper mapper = new ObjectMapper(); // Reusable ObjectMapper for JSON operations

    private static void isMetaDataValidJson(String metadata) {
        try {
            // Tries to parse the JSON string to validate its structure
            mapper.readTree(metadata);
        } catch (IOException e) {
            // Handles the case when the parsing fails due to invalid JSON format
            log.error("The specified metadata is not valid JSON: " + metadata); // Logs the invalid JSON error
            // Throws a custom exception with detailed error information
            throw new CustomRestAPIException(
                    "The specified metadata is not valid JSON. Error: ${e.getMessage()}", // User-friendly error message
                    "Invalid JSON", // Specific error code
                    HttpStatus.BAD_REQUEST // HTTP status code indicating a client-side error
            );
        } catch (RuntimeException e) {
            // Handles unexpected runtime exceptions and logs the error
            log.error("The specified metadata is not valid JSON: " + metadata);
            // Logs additional details to investigate runtime issues
            throw e; // Re-throws the runtime exception
        }
    }


    @Override
    String getdocuments(String tenant,
                        String archive,
                        String maps_name,
                        String maps_org,
                        String maps_key,
                        List<String> andFilter,
                        List<String> orFilter,
                        List<String> inFilter,
                        LocalDate fromSortDate,
                        LocalDate toSortDate,
                        int start,
                        int pageSize,
                        SortOrderEnum sortOrder) {
        try {
            restCachedService.isTenantValid(tenant);
            restCachedService.isArchiveValid(tenant, archive);

            // Build your mapsFilter from the user’s request
            LinkedHashMap mapsFilter = new LinkedHashMap()
            // E.g., if name or key are relevant to the document's maps:
            if (maps_name) {
                mapsFilter.put("maps.name", maps_name)
            }
            if (maps_org) {
                mapsFilter.put("maps.org", maps_org)
            }
            if (maps_key) {
                mapsFilter.put("maps.key", maps_key)
            }

            // Build a searchFilter if you also have search-based input
            LinkedHashMap<String, Object> searchFilter = new LinkedHashMap<>()

            // We'll gather conditions in 'andList' for $and. Then if orFilter is present, that will become one entry in andList.
            def andList = []

            // 1) Handle andFilter
            def andConditions = parseFilterExpressions(andFilter)
            if (!andConditions.isEmpty()) {
                andList.addAll(andConditions)
            }

            // 2) Handle orFilter
            def orConditions = parseFilterExpressions(orFilter)
            if (!orConditions.isEmpty()) {
                andList << ['$or': orConditions]
            }

            // 3) Handle inFilter -> if the user can repeat "inFilter=field=Value", gather them by field into { "$in": [...] }
            if (inFilter) {
                // e.g. [ "metadata.documentType=FAKTURA", "metadata.documentType=EDIINVOICE"]
                def inMap = [:].withDefault {
                    []
                }
                inFilter.each {expr ->
                    def parts = expr.split('=')
                    if (parts.size() == 2) {
                        def field = parts[0]
                        def val = parts[1]
                        inMap[field] << val
                    }
                }
                inMap.each {field, valList ->
                    andList << [(field): ['$in': valList]]
                }
            }

            // 4) Date range with fallback for sortdate => uploadDate
            if (fromSortDate || toSortDate) {
                def dateRangeQuery = [:]
                if (fromSortDate) {
                    dateRangeQuery['$gte'] = fromSortDate
                }
                if (toSortDate) {
                    dateRangeQuery['$lte'] = toSortDate
                }
                // We'll create an OR with two conditions:
                // - metadata.sortdate in [range]
                // - if sortdate doesn't exist, uploadDate in [range]
                def dateOrBlock = [
                        ['metadata.sortdate': dateRangeQuery],
                        [
                                'metadata.sortdate': ['$exists': false],
                                'uploadDate'       : dateRangeQuery
                        ]
                ]
                andList << ['$or': dateOrBlock]
            }

            // Combine everything into a top-level query. If multiple items exist, wrap them in $and
            if (andList.size() == 1) {
                searchFilter.putAll(andList[0])
            } else if (!andList.isEmpty()) {
                searchFilter['$and'] = andList
            }

            def results = mongoService.getMongoDataPage(
                    tenant,
                    archive,
                    mapsFilter,
                    searchFilter,
                    start,
                    pageSize,
                    sortOrder
            )

            // Now `results` is a List<MongoTempDocument> (or however it’s defined).
            // Convert to JSON
            ObjectMapper objectMapper = new ObjectMapper()
            return objectMapper.writeValueAsString("size": results.size(), "documents": results)
        } catch (CustomRestAPIException ex) {
            // Re-throw any specific exceptions encountered during validation or processing
            throw ex;
        }


    }

    private List<Map<String, Object>> parseFilterExpressions(List<String> filters) {
        def conditions = []
        if (filters) {
            filters.each {expr ->
                def parts = expr.split('=')
                if (parts.size() == 2) {
                    // e.g. "metadata.someField=SomeValue"
                    def field = parts[0]
                    def value = parts[1]
                    conditions << [(field): value]
                } else if (parts.size() == 3) {
                    // e.g. "metadata.amount=$gte=100"
                    def field = parts[0]
                    def operator = parts[1]
                    def value = parts[2]
                    conditions << [(field): [(operator): value]]
                }
            }
        }
        return conditions
    }
}