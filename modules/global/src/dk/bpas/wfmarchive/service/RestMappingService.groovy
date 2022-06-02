package dk.bpas.wfmarchive.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.haulmont.cuba.core.entity.FileDescriptor
import dk.bpas.wfmarchive.entity.RestMapping
import org.bson.Document
import org.springframework.web.multipart.MultipartFile

public interface RestMappingService {
    String NAME = "wfmarchive_RestMappingService";

    public String adddocument(String tenant, String archive, String documentype, String mapping, String metadata, FileDescriptor file)

    Document getMappedMetadataFields(String tenant, RestMapping restMapping, ObjectMapper metadata)


}