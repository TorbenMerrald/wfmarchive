package dk.bpas.wfmarchive.web.controllers.rest;

import com.google.common.base.Strings;
import com.haulmont.cuba.core.app.DataService;
import com.haulmont.cuba.core.entity.FileDescriptor;
import com.haulmont.cuba.core.global.*;
import com.haulmont.cuba.gui.upload.FileUploadingAPI;
import com.haulmont.cuba.security.global.UserSession;
import dk.bpas.wfmarchive.entity.SortOrderEnum;
import dk.bpas.wfmarchive.service.CustomRestAPIException;
import dk.bpas.wfmarchive.service.MongoService;
import dk.bpas.wfmarchive.service.RestCachedService;
import dk.bpas.wfmarchive.service.RestMappingService;
import groovy.util.logging.Slf4j;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Nullable;
import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Api(description = "API used to archive and retrieve documents from WFM Archive")
@RestController("restapi_DocumentsController")
@RequestMapping(value = "api/documents", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
class DocumentsRestController {

    protected static final String FILE_UPLOAD_PERMISSION_NAME = "cuba.restApi.fileUpload.enabled";
    private static final Logger log = org.slf4j.LoggerFactory.getLogger(DocumentsRestController.class);
    @Inject
    protected Metadata metadata;
    @Inject
    protected TimeSource timeSource;
    @Inject
    protected DataService dataService;
    @Inject
    protected UserSessionSource userSessionSource;

    @Inject
    protected DataManager dataManager;

    @Inject
    protected FileLoader fileLoader;

    @Inject
    protected FileUploadingAPI fileUploadingAPI;

    @Autowired
    private RestMappingService restMappingService;

    @Autowired
    private RestCachedService restCachedService;

    @Autowired
    private MongoService mongoService;

    @ApiOperation("Add a new document")
    @PostMapping(value = "/{tenant}/{archive}")
    public String adddocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive to store file in", name = "archive", type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "Documenttype", name = "documenttype") @RequestParam String documenttype,
            @ApiParam(value = "Mapping", name = "mapping") @RequestParam(required = false) String mapping,
            @ApiParam(value = "Metadata field values as JSON", name = "metadata") @RequestParam String metadata,
            @ApiParam(value = "File to archive", name = "file") @RequestParam("file") MultipartFile file) throws FileStorageException, IOException {

        // Verify that the upload user's rights are set correctly
        checkFileUploadPermission();

        // Check
        File tempfile;
        if (file.getSize() > 0) {

            // Upload the file to the cuba temp area
            UUID fileId = fileUploadingAPI.createNewFileId();
            tempfile = fileUploadingAPI.getFile(fileId);
            file.transferTo(tempfile);

        } else {
            throw new CustomRestAPIException("File has not been specified",
                    "File parameter has no content",
                    HttpStatus.BAD_REQUEST);
        }

        Tika tika = new Tika();
        String contentType = tika.detect(file.getOriginalFilename());

        return restMappingService.adddocument(tenant, archive, documenttype, mapping, tempfile, file.getOriginalFilename(), contentType, metadata);

    }

    protected void checkFileExists(@Nullable String id) {
        if (Strings.isNullOrEmpty(id)) {
            return;
        }
        LoadContext<FileDescriptor> ctx = new LoadContext<>(FileDescriptor.class)
                .setId(UUID.fromString(id));
        FileDescriptor fileDescriptor = dataManager.load(ctx);

        if (fileDescriptor != null) {
            log.error("File with id = {} already exists", id);
            throw new CustomRestAPIException("File already exists",
                    String.format("File with id = %s already exists", id),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    protected void checkFileUploadPermission() {
        UserSession userSession = userSessionSource.getUserSession();
        if (!userSession.isSpecificPermitted(FILE_UPLOAD_PERMISSION_NAME)) {
            String err = FILE_UPLOAD_PERMISSION_NAME + " is not permitted for user " + userSession.getUser().getLogin();
            log.warn(err);
            throw new CustomRestAPIException(err, "File upload is not permitted", HttpStatus.FORBIDDEN);
        }
    }


    @GetMapping(value = "/{tenant}/{archive}/{documentid}", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ResponseBody
    @ApiOperation("Retrieve a specific document - remember to set access_token in querystring")
    public ResponseEntity<InputStreamResource> getdocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive from where to retrieve the document", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "Document ID of the document", name = "documentid", type = "String", required = true, example = "62a83a7a65cb030b2903e75d") @PathVariable("documentid") String documentid,
            @ApiParam(value = "access_token received from authentication", name = "access_token", type = "String", required = false, example = "OuvkEvkTBE9Exqcsp3c-NDYZkSo") @RequestParam(required = false) String access_token) throws IOException {

        //  TODO Det går galt med kontrol af rettighederne i testmiljøet
        //  restCachedService.isTenantValid(tenant);
        //  restCachedService.isArchiveValid(tenant, archive);

        String tempfileString = mongoService.getTempFilePathFromArchive(archive, documentid).toString();
        File tempfile = new File(tempfileString);

        Tika tika = new Tika();
        String contentType = tika.detect(tempfileString);

        // HttpHeaders headers = new HttpHeaders();
        // headers.add("X-Frame-Options", "SAMEORIGIN");

        return ResponseEntity.ok().contentType(MediaType.valueOf(contentType)).body(new InputStreamResource(Files.newInputStream(tempfile.toPath())));

    }


    @DeleteMapping(value = "/{tenant}/{archive}/{documentid}")
    @ResponseBody
    @ApiOperation("Delete a specific document - remember to set access_token in querystring")
    public String deletedocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive from where to retrieve the document", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "Document ID of the document", name = "documentid", type = "String", required = true, example = "62a83a7a65cb030b2903e75d") @PathVariable("documentid") String documentid,
            @ApiParam(value = "access_token received from authentication", name = "access_token", type = "String", required = false, example = "OuvkEvkTBE9Exqcsp3c-NDYZkSo") @RequestParam(required = false) String access_token) throws IOException {

        restCachedService.isTenantValid(tenant);
        restCachedService.isArchiveValid(tenant, archive);

        return restMappingService.deletedocument(tenant, archive, documentid);


    }


    @GetMapping(value = "/{tenant}/{archive}")
    @ResponseBody
    @ApiOperation("Retrieve a list of documents from a specific folder - all metadata for each document is returned.")
    public String getdocuments(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive from where to retrieve the documents", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "Retrieves all documents in the folder name", name = "maps_name", type = "String", required = true, example = "VENDOR")
            @RequestParam(name = "maps_name", required = true) String maps_name,
            @ApiParam(value = "Retrieves all documents in the organization - set to null if not being used", name = "maps_org", type = "String", required = true, example = "null")
            @RequestParam(name = "maps_org", required = true) String maps_org,
            @ApiParam(value = "Retrieves all documents in the maps key", name = "maps_key", type = "String", required = true, example = "4711")
            @RequestParam(name = "maps_key", required = true) String maps_key,
            @ApiParam(value = "You can filter on one and more metadata fields (optional) - add multiple andFilter parms if needed", name = "andFilter", required = false, example = "metadata.kundenr=4711")
            @RequestParam(name = "andFilter", required = false) List<String> andFilter,
            @ApiParam(value = "You can filter on one or more metadata fields (optional) - add multiple orFilter parms if needed", name = "orFilter", required = false, example = "metadata.documentType=Invoice")
            @RequestParam(name = "orFilter", required = false) List<String> orFilter,
            @ApiParam(value = "You can filter on IN more metadata fields (optional) - add multiple inFilter parms if needed", name = "inFilter", required = false, example = "metadata.documentType=Invoice")
            @RequestParam(name = "inFilter", required = false) List<String> inFilter,
            @ApiParam(value = "From sortDate in the format yyyyMMdd (optional)", name = "fromSortDate", required = false, example = "20200201")
            @DateTimeFormat(pattern = "yyyyMMdd")
            @RequestParam(name = "fromSortDate", required = false) LocalDate fromSortDate,
            @ApiParam(value = "To sortDate in the format yyyyMMdd (optional)", name = "toSortdate", required = false, example = "20220430")
            @DateTimeFormat(pattern = "yyyyMMdd")
            @RequestParam(name = "toSortDate", required = false) LocalDate toSortDate,
            @ApiParam(value = "Number of records to offset (optional, default value is 0)", name = "offset", required = false, example = "0")
            @RequestParam(name = "offset", defaultValue = "0") int offset,
            @ApiParam(value = "Maximum number of records to return (optional, default value is 25)", name = "limit", required = false, example = "25")
            @RequestParam(name = "limit", defaultValue = "25") int limit,
            @ApiParam(value = "Sort order for the returned documents (optional, ASCENDING or DESCENDING)", name = "sortorder", required = false, example = "ASCENDING")
            @RequestParam(name = "sortorder", defaultValue = "ASCENDING") SortOrderEnum sortorder
    ) {

        return restMappingService.getdocuments(tenant, archive, maps_name, maps_org, maps_key, andFilter, orFilter, inFilter, fromSortDate, toSortDate, offset, limit, sortorder);
    }

    /*
    @DeleteMapping(value = "/documents/{tenant}/{archive}/{guid}")
    @ResponseBody
    @ApiOperation("Permanently delete a document")
    public boolean deletedocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive from where to delete the document", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "GUID of the document", name = "guid", type = "String", required = true, example = "c4203308-31c0-43b2-9bbc-a76f75336d43") @PathVariable("guid") String guid) {
        return true;
    }

    @PatchMapping(value = "/documents/{tenant}/{archive}/{guid}}",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.MULTIPART_FORM_DATA_VALUE})
    @ResponseBody
    @ApiOperation(value = "Update specified fields on an existing document in the archive")
    public boolean updatedocument(
            @ApiParam(value = "Tenant", name = "tenant", type = "String", required = true, example = "default") @PathVariable("tenant") String tenant,
            @ApiParam(value = "Archive where the document is stored", name = "archive", required = true, type = "String", example = "A10") @PathVariable("archive") String archive,
            @ApiParam(value = "GUID of the document", name = "guid", type = "String", required = true, example = "c4203308-31c0-43b2-9bbc-a76f75336d43") @PathVariable("guid") String guid,
            @ApiParam(value = "JSON with fields who need to be updated", required = true, name = "metadata") @RequestPart("metadata") String json) {
        return true;
    }
*/


}
