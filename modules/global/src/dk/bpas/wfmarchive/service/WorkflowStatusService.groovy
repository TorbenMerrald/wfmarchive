package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.config.WorkflowManagerConfig
import okhttp3.OkHttpClient;

public interface WorkflowStatusService {
    String NAME = "wfmarchive_WorkflowStatusService";

    def LoginToWorkflowManager(OkHttpClient okHttpClient, String archive)

    WorkflowManagerConfig getWorkflowManagerConfig()

    def getWorkflowStatus(String archive, String barcode)

}