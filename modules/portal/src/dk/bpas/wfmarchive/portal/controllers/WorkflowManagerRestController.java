package dk.bpas.wfmarchive.portal.controllers;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import dk.bpas.wfmarchive.pojos.*;
import dk.bpas.wfmarchive.service.CustomControllerService;
import groovy.util.logging.Slf4j;
import io.swagger.annotations.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.inject.Inject;

@RestController
@RequestMapping(value = "api/workflowmanager", produces = MediaType.APPLICATION_XML_VALUE)
@Api(description = "API used to communicate from GBS Workflow Manager to WFM Archive", value = "Workflow Manager")
@Slf4j
class WorkflowManagerRestController {

    @Inject
    protected CustomControllerService customControllerService;

    @PostMapping("/getDocumentFields")
    @ApiOperation(value = "Retrieve the document metafields from MongoDb", notes = "We are posting an XML, and get an XML back", response = GetDocumentFieldsReply.class)
    public @ResponseBody ResponseEntity<String> getDocumentFields(@RequestBody String getDocumentFieldsStr) {

        XmlMapper xmlMapper = new XmlMapper();
        GetDocumentFields getDocumentFields;
        try {
            getDocumentFields = xmlMapper.readValue(getDocumentFieldsStr, GetDocumentFields.class);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }

        try {
            String xml = xmlMapper.writeValueAsString(customControllerService.GetDocumentFields(getDocumentFields));
            return new ResponseEntity<String>(xml, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }


    }


    /**
     * Method does the XML serialization and deserialization itself using the extension for Jackson JSON processor for
     * XML (https://github.com/FasterXML/jackson-dataformat-xml). Method takes String as request body and returns string
     * with a POJO serialized into string XML.
     */
    @PostMapping(value = "/updateFolderOnDocument")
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
    public @ResponseBody ResponseEntity<String> updateFolderOnDocument(@ApiParam("{controller.mycustomcontroller}") @RequestBody String updateFolderOnDocumentStr) {
        XmlMapper xmlMapper = new XmlMapper();
        UpdateFolderOnDocument updateFolderOnDocument;
        try {
            updateFolderOnDocument = xmlMapper.readValue(updateFolderOnDocumentStr, UpdateFolderOnDocument.class);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }

        try {
            return new ResponseEntity<String>(xmlMapper.writeValueAsString(customControllerService.UpdateFolderOnDocument(updateFolderOnDocument)), HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Cannot serialize UpdateFolderOnDocumentReply", e);
        }
    }

    /**
     * Method does the XML serialization and deserialization itself using the extension for Jackson JSON processor for
     * XML (https://github.com/FasterXML/jackson-dataformat-xml). Method takes String as request body and returns string
     * with a POJO serialized into string XML.
     */
    @PostMapping(value = "/updateFieldsOnDocument")
    public @ResponseBody ResponseEntity<String> updateFieldsOnDocument(@ApiParam("{controller.mycustomcontroller}") @RequestBody String updateFieldsOnDocumentStr) {
        XmlMapper xmlMapper = new XmlMapper();
        UpdateFieldsOnDocument updateFieldsOnDocument;
        try {
            updateFieldsOnDocument = xmlMapper.readValue(updateFieldsOnDocumentStr, UpdateFieldsOnDocument.class);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }

        try {
            return new ResponseEntity<String>(xmlMapper.writeValueAsString(customControllerService.UpdateFieldsOnDocument(updateFieldsOnDocument)), HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    /**
     * Method does the XML serialization and deserialization itself using the extension for Jackson JSON processor for
     * XML (https://github.com/FasterXML/jackson-dataformat-xml). Method takes String as request body and returns string
     * with a POJO serialized into string XML.
     */
    @PostMapping("/startDocumentOnPostProcess")
    public @ResponseBody ResponseEntity<String> startDocumentOnPostProcess(@RequestBody String startDocumentOnPostProcessStr) {

        XmlMapper xmlMapper = new XmlMapper();
        StartDocumentOnPostProcess startDocumentOnPostProcess;
        try {
            startDocumentOnPostProcess = xmlMapper.readValue(startDocumentOnPostProcessStr, StartDocumentOnPostProcess.class);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }

        try {
            return new ResponseEntity<String>(xmlMapper.writeValueAsString(customControllerService.StartDocumentOnPostProcess(startDocumentOnPostProcess)), HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }

    }

}
