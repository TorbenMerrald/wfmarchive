package dk.bpas.wfmarchive.service;

import com.haulmont.addon.bproc.entity.ProcessInstanceData;

import java.util.Map;

public interface ProcessRuntimeService {
    String NAME = "wfmarchive_ProcessRuntimeService";

    ProcessInstanceData startProcessInstanceByKeyAndTenantId(String processDefinitionKey, String businessKey, Map<String, Object> variables, String tenantId);
}