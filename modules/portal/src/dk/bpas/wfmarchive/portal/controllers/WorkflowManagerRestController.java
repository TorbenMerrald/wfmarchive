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
    public @ResponseBody ResponseEntity<String> updateFolderOnDocument(@ApiParam("{controller.mycustomcontroller}") @RequestBody String updateFolderOnDocumentStr) {
        XmlMapper xmlMapper = new XmlMapper();
        UpdateFolderOnDocument updateFolderOnDocument;
        try {
            updateFolderOnDocument = xmlMapper.readValue(updateFolderOnDocumentStr, UpdateFolderOnDocument.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize input XML into UpdateFolderOnDocument object: " + e.getMessage());
        }

        try {
            return new ResponseEntity<String>(xmlMapper.writeValueAsString(customControllerService.UpdateFolderOnDocument(updateFolderOnDocument)), HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize the response into XML: " + e.getMessage(), e);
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
            throw new RuntimeException("Failed to deserialize input XML into UpdateFieldsOnDocument object: " + e.getMessage());
        }

        try {
            return new ResponseEntity<String>(xmlMapper.writeValueAsString(customControllerService.UpdateFieldsOnDocument(updateFieldsOnDocument)), HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize the response into XML: " + e.getMessage(), e);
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
