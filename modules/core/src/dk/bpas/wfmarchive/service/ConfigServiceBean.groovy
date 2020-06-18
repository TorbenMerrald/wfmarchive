package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.config.WorkflowManagerConfig;
import org.springframework.stereotype.Service

import javax.inject.Inject;

@Service(ConfigService.NAME)
public class ConfigServiceBean implements ConfigService {

    @Inject
    WorkflowManagerConfig workflowManagerConfig

    @Override
    WorkflowManagerConfig wfmManagerConfig() {
        return workflowManagerConfig
    }
}