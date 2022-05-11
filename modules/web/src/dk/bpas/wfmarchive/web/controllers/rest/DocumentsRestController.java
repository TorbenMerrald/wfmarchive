package dk.bpas.wfmarchive.web.controllers.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import dk.bpas.wfmarchive.entity.DocumentFields;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiParam;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@RestController
@Api(description = "API used to archive and retrieve documents from WFM Archive")
class DocumentsRestController {

    @PostMapping(value = "/documents",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.MULTIPART_FORM_DATA_VALUE},
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public boolean documents(
            @ApiParam(value = "Archive to store file in", name = "Archive", type = "String", example = "A10") @RequestPart("archive") String archive,
            @ApiParam(value = "Fields and corresponding values as JSON", name = "Field values", type = "ObjectMapper", example = "{}") @RequestPart("metadata") ObjectMapper json,
            @ApiParam(value = "File to archive", name = "File") @RequestPart("file") @Valid @NotNull @NotBlank MultipartFile file) {
        return true;
    }

}