package dk.bpas.wfmarchive.service

import com.fasterxml.jackson.databind.ObjectMapper
import dk.bpas.wfmarchive.entity.RestMapping
import dk.bpas.wfmarchive.pojos.rest.DocumentRequest
import dk.bpas.wfmarchive.pojos.rest.DocumentResponse
import org.bson.Document

public interface RestMappingService {
    String NAME = "wfmarchive_RestMappingService";

    public DocumentResponse adddocument(String tenant, String archive, DocumentRequest parameters)

    Document getMappedMetadataFields(String tenant, RestMapping restMapping, ObjectMapper metadata)


}