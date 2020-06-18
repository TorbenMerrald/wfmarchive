package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.pojos.GetDocumentFields
import dk.bpas.wfmarchive.pojos.GetDocumentFieldsReply
import dk.bpas.wfmarchive.pojos.StartDocumentOnPostProcess
import dk.bpas.wfmarchive.pojos.StartDocumentOnPostProcessReply
import dk.bpas.wfmarchive.pojos.UpdateFolderOnDocument
import dk.bpas.wfmarchive.pojos.UpdateFolderOnDocumentReply
import net.sf.saxon.query.UpdateAgent;

public interface CustomControllerService {
    String NAME = "wfmarchive_CustomControllerService";

    GetDocumentFieldsReply GetDocumentFields(GetDocumentFields getDocumentFields)
    UpdateFolderOnDocumentReply UpdateFolderOnDocument(UpdateFolderOnDocument updateFolderOnDocument)
    StartDocumentOnPostProcessReply StartDocumentOnPostProcess(StartDocumentOnPostProcess startDocumentOnPostProcess)

}