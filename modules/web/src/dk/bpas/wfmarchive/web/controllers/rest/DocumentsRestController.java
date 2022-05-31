package dk.bpas.wfmarchive.web.controllers.rest;

import dk.bpas.wfmarchive.pojos.rest.DocumentRequest;
import dk.bpas.wfmarchive.pojos.rest.DocumentResponse;
import dk.bpas.wfmarchive.service.RestMappingService;
import groovy.util.logging.Slf4j;
import io.swagger.annotations.*;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController("restapi_DocumentsController")
@RequestMapping(value = "api/documents", produces = MediaType.APPLICATION_JSON_VALUE)
@Api(description = "API used to archive and retrieve documents from WFM Archive")
class DocumentsRestController {

    private static final Logger log = org.slf4j.LoggerFactory.getLogger(DocumentsRestController.class);

    @Autowired
    private RestMappingService restMappingService;

    @PostMapping(value = "/{tenant}/{archive}",
            // consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.MULTIPART_FORM_DATA_VALUE},
            consumes = {MediaType.APPLICATION_JSON_VALUE},
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    @ApiOperation("Add a new document")
    public ResponseEntity<DocumentResponse> adddocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive to store file in", name = "archive", type = "String", required = true, example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "Parameter values as JSON", name = "parameters", required = true) @Valid @RequestBody DocumentRequest parameters)
    // @ApiParam(value = "File to archive", name = "file", required = true) @RequestPart("file") @Valid @NotNull @NotBlank MultipartFile file)
    {

        ResponseEntity.BodyBuilder responseBuilder = ResponseEntity.status(HttpStatus.OK);
        return responseBuilder.body(restMappingService.adddocument(tenant, archive, parameters));
    }

    @GetMapping(value = "/documents/{tenant}/{archive}/{guid}", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ResponseBody
    @ApiOperation("Retrieve a specific document")
    public boolean getdocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive from where to retrieve the document", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "GUID of the document", name = "guid", type = "String", required = true, example = "c4203308-31c0-43b2-9bbc-a76f75336d43") @PathVariable("guid") String guid) {
        return true;
    }

    @GetMapping(value = "/documents/{tenant}/{archive}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    @ApiOperation("Retrieve a list of documents from a specific folder - all metadata for each document is returned")
    public boolean getdocuments(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive from where to retrieve the document", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "Retrieves all documents in the folder name", name = "name", type = "String", required = true, example = "VENDOR") @RequestParam("name") String name,
            @ApiParam(value = "Retrieves all documents in the folder key", name = "key", type = "String", required = true, example = "4711") @RequestParam("key") String key,
            @ApiParam(value = "You can filter on one or more documenttypes - Separate documenttypes with ,", name = "documenttypes", example = "Invoice,EDIInvoice") @RequestParam("documenttypes") List<String> documenttypes,
            @ApiParam(value = "From date in the format yyyyMMdd", name = "fromdate", example = "20200201") @RequestParam("fromdate") @DateTimeFormat(pattern = "yyyyMMdd") LocalDate fromdate,
            @ApiParam(value = "To date in the format yyyyMMdd", name = "todate", example = "20220430") @RequestParam("todate") @DateTimeFormat(pattern = "yyyyMMdd") LocalDate todate
    ) {

        return true;
    }

    @DeleteMapping(value = "/documents/{tenant}/{archive}/{guid}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    @ApiOperation("Permanently delete a document")
    public boolean deletedocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive from where to delete the document", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "GUID of the document", name = "guid", type = "String", required = true, example = "c4203308-31c0-43b2-9bbc-a76f75336d43") @PathVariable("guid") String guid) {
        return true;
    }

    @PatchMapping(value = "/documents/{tenant}/{archive}/{guid}}",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.MULTIPART_FORM_DATA_VALUE},
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    @ApiOperation(value = "Update specified fields on an existing document in the archive", response = CropDto.class)
    public boolean updatedocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive where the document is stored", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "GUID of the document", name = "guid", type = "String", required = true, example = "c4203308-31c0-43b2-9bbc-a76f75336d43") @PathVariable("guid") String guid,
            @ApiParam(value = "JSON with fields who need to be updated", required = true, name = "metadata") @RequestPart("metadata") @Valid @NotNull @NotBlank String json) {
        return true;
    }

    // Nedenstående er et eksempel på, hvordan Swagger dokumentationen kan få tilføjet retur eksempler - Kan udvides under implementeringen

    @ApiModel("Crop")
    public class CropDto {

        @ApiModelProperty(name = "Unique guid", position = 1, example = "7aaee0e2-6884-4fd7-ba63-21d76723dce2")
        public UUID id;
        @ApiModelProperty(name = "Unique code", position = 2, example = "squ")
        public String code;
        @ApiModelProperty(name = "Unique name", position = 3, example = "Squash")
        public String name;
        @ApiModelProperty(position = 4, example = "Cucurbita pepo L.")
        public String description;
    }

    public class Field {
        String name;
        String value;
    }
}

