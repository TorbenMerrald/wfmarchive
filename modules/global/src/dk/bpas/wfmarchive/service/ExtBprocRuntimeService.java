package dk.bpas.wfmarchive.service;

import com.haulmont.addon.bproc.entity.ProcessInstanceData;

import java.util.Map;

public interface ExtBprocRuntimeService {
    String NAME = "wfmarchive_ExtBprocRuntimeService";

    public ProcessInstanceData startProcessInstanceByKeyAndTenantId(String processDefinitionKey, String businessKey, Map<String, Object> variables, String tenantId);

}