package dk.bpas.wfmarchive.service;

import com.haulmont.addon.bproc.entity.ProcessInstanceData;
import com.haulmont.addon.bproc.service.BprocRuntimeServiceBean;
import org.flowable.engine.ProcessEngines;
import org.flowable.engine.runtime.ProcessInstance;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component(ExtBprocRuntimeServiceBean.NAME)
public class ExtBprocRuntimeServiceBean extends BprocRuntimeServiceBean {
    public static final String NAME = "wfmarchive_ExtBprocRuntimeServiceBean";


    public ProcessInstanceData startProcessInstanceByKeyAndTenantId(String processDefinitionKey, String businessKey, Map<String, Object> variables, String tenantId) {
        fillAuthenticatedUserId(userSessionSource.getUserSession().getCurrentOrSubstitutedUser());
        ProcessInstance processInstance = ProcessEngines.getDefaultProcessEngine().getRuntimeService()
                .startProcessInstanceByKeyAndTenantId(processDefinitionKey, businessKey, variables, tenantId);

        fillAuthenticatedUserId(null);
        return engineEntitiesConverter.createProcessInstanceData(processInstance);
    }

    
}