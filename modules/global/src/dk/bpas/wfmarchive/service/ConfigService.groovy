package dk.bpas.wfmarchive.service;

import dk.bpas.wfmarchive.config.WorkflowManagerConfig;

public interface ConfigService {
    String NAME = "wfmarchive_ConfigService";
    WorkflowManagerConfig wfmManagerConfig()
}