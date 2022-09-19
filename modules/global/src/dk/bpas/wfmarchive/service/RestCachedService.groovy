package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.RestMapping
import dk.bpas.wfmarchive.entity.RestMappingFields;

public interface RestCachedService {
    String NAME = "wfmarchive_RestMappingCachedService";

    RestMappingFields getRestMappedField(String tenant, RestMapping restMapping, DocumentFields documentField)

    DocumentFields getDocumentField(DocumentFields documentField)

    def isMapping(String tenant, String archive, String mapping, String documenttype)

    def isTenantValid(String tenant)

    def isArchiveValid(String tenant, String archive)

    def isDocumenttype(String tenant, String archive, String documenttype)


    List<RestMapping> getMapping(String tenant, String archive, String mapping, String documenttype)

    DocumentType getDocumentType(String tenant, String archive, String documenttype)


}