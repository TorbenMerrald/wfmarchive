package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.pojos.*

public interface CustomControllerService {
    String NAME = "wfmarchive_CustomControllerService";

    GetDocumentFieldsReply GetDocumentFields(GetDocumentFields getDocumentFields)

    UpdateFolderOnDocumentReply UpdateFolderOnDocument(UpdateFolderOnDocument updateFolderOnDocument)

    StartDocumentOnPostProcessReply StartDocumentOnPostProcess(StartDocumentOnPostProcess startDocumentOnPostProcess)

    UpdateFieldsOnDocumentReply UpdateFieldsOnDocument(UpdateFieldsOnDocument updateFieldsOnDocument)

}