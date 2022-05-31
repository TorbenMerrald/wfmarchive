package dk.bpas.wfmarchive.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.haulmont.cuba.core.global.DataManager
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.MappingFields
import dk.bpas.wfmarchive.entity.RestMapping
import dk.bpas.wfmarchive.entity.RestMappingFields
import dk.bpas.wfmarchive.pojos.rest.DocumentRequest
import dk.bpas.wfmarchive.pojos.rest.DocumentResponse
import groovy.util.logging.Slf4j
import org.bson.Document
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.net.http.HttpResponse
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter


@Slf4j
@Service(RestMappingService.NAME)
public class RestMappingServiceBean implements RestMappingService {


    @Inject
    DataManager dataManager

    @Override
    public DocumentResponse adddocument(String tenant, String archive, DocumentRequest parameters) {


        /*    UriComponents uriComponents = UriComponentsBuilder.fromHttpUrl(request.getRequestURL().toString())
                    .path("/{id}")
                    .buildAndExpand(entity.getId().toString());*/

        try {


            if (!isTenantValid(tenant)) {
                throw new RestAPIException("The archive: ${archive} in tenant: ${tenant} is not valid", "", HttpStatus.BAD_REQUEST)
            }

            if (!isArchiveValid(tenant, archive)) {
                throw new RestAPIException("The archive: ${archive} in tenant: ${tenant} is not valid", "", HttpStatus.BAD_REQUEST)
            }

            if (!isDocumenttype(tenant, archive, parameters.documenttype)) {
                throw new RestAPIException("The documenttype ${parameters.documenttype} in the archive: ${archive} in tenant: ${tenant} is not valid", "", HttpStatus.BAD_REQUEST)
            }

            if (!isMapping(tenant, archive, parameters.mapping)) {
                throw new RestAPIException("The mapping ${parameters.mapping} in the archive: ${archive} in tenant: ${tenant} is not valid", "", HttpStatus.BAD_REQUEST)
            }


        } catch (Exception ex) {
            throw ex;
        }

        return new DocumentResponse(id: "123", message: "document created")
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
        return true
    }

    private boolean isArchiveValid(String tenant, String archive) {

        if (archive.equals("debug")) {
            return false
        } else {
            return true
        }

    }

    private boolean isDocumenttype(String tenant, String archive, String documenttype) {
        return true
    }

    private boolean isMapping(String tenant, String archive, String mapping) {
        return true
    }
}