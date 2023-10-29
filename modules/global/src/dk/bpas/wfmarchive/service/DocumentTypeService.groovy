package dk.bpas.wfmarchive.service


import dk.bpas.wfmarchive.entity.DocumentType


public interface DocumentTypeService {
    String NAME = "wfmarchive_DocumentTypeService";

    def CopyDocumentType(DocumentType documentType)

    def CreateRestMapping(DocumentType documentType)

    def isDocumentTypeSecured(String tenantId, String databaseName, String documentType)

    def isUserAccessToDocumentType(String tenantId, String databaseName, String documentType)

    def createDocumentTypeRole(DocumentType documentType)

}