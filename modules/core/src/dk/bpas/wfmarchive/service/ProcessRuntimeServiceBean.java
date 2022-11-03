package dk.bpas.wfmarchive.service;

import com.haulmont.addon.bproc.entity.ProcessInstanceData;
import com.haulmont.addon.bproc.util.EngineEntitiesConverter;
import com.haulmont.cuba.core.global.UserSessionSource;
import com.haulmont.cuba.security.entity.User;
import org.flowable.engine.ProcessEngines;
import org.flowable.engine.runtime.ProcessInstance;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.util.Map;

@Service(ProcessRuntimeService.NAME)
public class ProcessRuntimeServiceBean implements ProcessRuntimeService {

    @Inject
    protected EngineEntitiesConverter engineEntitiesConverter;

    @Inject
    protected UserSessionSource userSessionSource;

    @Override
    public ProcessInstanceData startProcessInstanceByKeyAndTenantId(String processDefinitionKey, String businessKey, Map<String, Object> variables, String tenantId) {
        fillAuthenticatedUserId(userSessionSource.getUserSession().getCurrentOrSubstitutedUser());
        ProcessInstance processInstance = ProcessEngines.getDefaultProcessEngine().getRuntimeService()
                .startProcessInstanceByKeyAndTenantId(processDefinitionKey, businessKey, variables, tenantId);
        fillAuthenticatedUserId(null);
        return engineEntitiesConverter.createProcessInstanceData(processInstance);
    }

    protected void fillAuthenticatedUserId(User user) {
        ProcessEngines.getDefaultProcessEngine().getIdentityService()
                .setAuthenticatedUserId(user != null ? user.getId().toString() : null);
    }

}