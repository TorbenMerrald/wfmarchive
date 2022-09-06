package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.CommitContext
import dk.bpas.wfmarchive.entity.DocumentType;

public interface DocumentTypeService {
    String NAME = "wfmarchive_DocumentTypeService";

    def CopyDocumentType(DocumentType documentType)

    def CreateRestMapping(DocumentType documentType)

}