package dk.bpas.wfmarchive.web.controllers.rest;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.haulmont.cuba.core.global.Configuration;
import com.haulmont.cuba.core.sys.AppContext;
import com.haulmont.cuba.core.sys.SecurityContext;
import com.haulmont.cuba.security.app.TrustedClientService;
import com.haulmont.cuba.security.global.UserSession;
import com.haulmont.cuba.web.auth.WebAuthConfig;
import dk.bpas.wfmarchive.pojos.*;
import dk.bpas.wfmarchive.service.CustomControllerService;
import io.swagger.annotations.*;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.inject.Inject;

@RestController
@RequestMapping("/rest/api")
@Api(description = "API used to communicate from GBS Workflow Manager to WFM Archive", value = "Workflow Manager")
@PreAuthorize("permitAll()")
class WorkflowManagerRestController {

    @Inject
    protected TrustedClientService trustedClientService;

    @Inject
    protected Configuration configuration;

    @Inject
    protected CustomControllerService customControllerService;


    @PostMapping(value = "/getDocumentFields")
    @RequestMapping(method = RequestMethod.POST, consumes = MediaType.APPLICATION_XML_VALUE, produces = MediaType.APPLICATION_XML_VALUE)
    @ResponseBody
    @ApiOperation(value = "Retrieve the document metafields from MongoDb", notes = "We are posting an XML, and get an XML back", response = GetDocumentFieldsReply.class)
    public String getDocumentFields(@RequestBody String getDocumentFieldsStr) {


        SecurityContext securityContext = createSystemSecurityContext();
        return AppContext.withSecurityContext(securityContext, () -> {
            XmlMapper xmlMapper = new XmlMapper();
            GetDocumentFields getDocumentFields;
            try {
                getDocumentFields = xmlMapper.readValue(getDocumentFieldsStr, GetDocumentFields.class);
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }

            try {
                return xmlMapper.writeValueAsString(customControllerService.GetDocumentFields(getDocumentFields));
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }
        });

    }


    /**
     * Method does the XML serialization and deserialization itself using the extension for Jackson JSON processor for
     * XML (https://github.com/FasterXML/jackson-dataformat-xml). Method takes String as request body and returns string
     * with a POJO serialized into string XML.
     */
    @PostMapping(value = "/updateFolderOnDocument")
    @ResponseBody
    @ApiImplicitParams({
            @ApiImplicitParam(
                    name = "document",
                    value = "The document metadata provided as WSDocument object encoded in JSON/XML format",
                    required = true,
                    dataType = "WSDocument",
                    paramType = "form",
                    examples = @Example(value = {@ExampleProperty(value = "{ \"fileName\":\"Help.pdf\",\"folderId\": 4, \"language\":\"en\" }")})),
            @ApiImplicitParam(name = "content", value = "File data", required = true, dataType = "file", paramType = "form")
    })
    @ApiResponses(value = {
            @ApiResponse(code = 401, message = "Authentication failed"),
            @ApiResponse(code = 500, message = "Generic error, see the response message")
    })
    public String updateFolderOnDocument(@ApiParam("{controller.mycustomcontroller}") @RequestBody String updateFolderOnDocumentStr) {
        SecurityContext securityContext = createSystemSecurityContext();
        return AppContext.withSecurityContext(securityContext, () -> {
            XmlMapper xmlMapper = new XmlMapper();
            UpdateFolderOnDocument updateFolderOnDocument;
            try {
                updateFolderOnDocument = xmlMapper.readValue(updateFolderOnDocumentStr, UpdateFolderOnDocument.class);
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }

            try {
                return xmlMapper.writeValueAsString(customControllerService.UpdateFolderOnDocument(updateFolderOnDocument));
            } catch (Exception e) {
                throw new RuntimeException("Cannot serialize UpdateFolderOnDocumentReply", e);
            }
        });
    }

    /**
     * Method does the XML serialization and deserialization itself using the extension for Jackson JSON processor for
     * XML (https://github.com/FasterXML/jackson-dataformat-xml). Method takes String as request body and returns string
     * with a POJO serialized into string XML.
     */
    @PostMapping(value = "/startDocumentOnPostProcess")
    @ResponseBody
    public String startDocumentOnPostProcess(@RequestBody String startDocumentOnPostProcessStr) {
        SecurityContext securityContext = createSystemSecurityContext();
        return AppContext.withSecurityContext(securityContext, () -> {
            XmlMapper xmlMapper = new XmlMapper();
            StartDocumentOnPostProcess startDocumentOnPostProcess;
            try {
                startDocumentOnPostProcess = xmlMapper.readValue(startDocumentOnPostProcessStr, StartDocumentOnPostProcess.class);
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }

            try {
                return xmlMapper.writeValueAsString(customControllerService.StartDocumentOnPostProcess(startDocumentOnPostProcess));
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }
        });

    }

    private SecurityContext createSystemSecurityContext() {
        String trustedClientPassword = configuration.getConfig(WebAuthConfig.class).getTrustedClientPassword();
        UserSession systemSession = trustedClientService.getSystemSession(trustedClientPassword);
        return new SecurityContext(systemSession);
    }

}
