package dk.bpas.wfmarchive.service

import okhttp3.OkHttpClient;

public interface WorkflowStatusService {
    String NAME = "wfmarchive_WorkflowStatusService";

    def LoginToWorkflowManager(OkHttpClient okHttpClient, String archive)

    def getWorkflowStatus(String archive, String barcode)

}