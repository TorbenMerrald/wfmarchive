package dk.bpas.wfmarchive.service;

import com.haulmont.addon.bproc.entity.ProcessDefinitionData;
import com.haulmont.addon.bproc.entity.ProcessInstanceData;
import com.haulmont.addon.bproc.service.BprocDmnRepositoryService;
import com.haulmont.addon.bproc.service.BprocRepositoryService;
import com.haulmont.addon.bproc.service.BprocRuntimeService;
import com.haulmont.cuba.core.global.Metadata;
import dk.bpas.wfmarchive.entity.ActivityInstanceData;
import org.flowable.engine.ProcessEngines;
import org.flowable.engine.runtime.ActivityInstance;
import org.flowable.engine.runtime.ActivityInstanceQuery;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.util.List;
import java.util.stream.Collectors;

@Service(ActivityInstanceDataService.NAME)
public class ActivityInstanceDataServiceBean implements ActivityInstanceDataService {

    @Inject
    private Metadata metadata;

    @Inject
    private BprocRepositoryService bprocRepositoryService;
    @Inject
    private BprocDmnRepositoryService bprocDmnRepositoryService;
    @Inject
    private BprocRuntimeService bprocRuntimeService;

    @Override
    public List<ActivityInstanceData> getActivityInstances() {
        ActivityInstanceQuery query = ProcessEngines.getDefaultProcessEngine().getRuntimeService().createActivityInstanceQuery();
        query.unfinished()
                .orderByProcessDefinitionId()
                .asc()
                .orderByActivityName()
                .asc();
        List<ActivityInstance> activityInstances = query.list();
        return activityInstances.stream()
                .map(this::buildActivityInstanceData)
                .collect(Collectors.toList());
    }

    private ActivityInstanceData buildActivityInstanceData(ActivityInstance activityInstance) {
        ActivityInstanceData activityInstanceData = metadata.create(ActivityInstanceData.class);
        activityInstanceData.setId(activityInstance.getId());
        activityInstanceData.setActivityId(activityInstance.getActivityId());
        activityInstanceData.setActivityName(activityInstance.getActivityName());
        activityInstanceData.setActivityType(activityInstance.getActivityType());
        activityInstanceData.setAssignee(activityInstance.getAssignee());
        activityInstanceData.setDurationInMillis(activityInstance.getDurationInMillis());
        activityInstanceData.setEndTime(activityInstance.getEndTime());
        activityInstanceData.setExecutionId(activityInstance.getExecutionId());
        activityInstanceData.setProcessDefinitionId(activityInstance.getProcessDefinitionId());
        activityInstanceData.setProcessInstanceId(activityInstance.getProcessInstanceId());
        activityInstanceData.setTaskId(activityInstance.getTaskId());


        ProcessDefinitionData processDefinitionData = bprocRepositoryService.getProcessDefinitionById(activityInstance.getProcessDefinitionId());
        activityInstanceData.setProcessDefinitionKey(processDefinitionData.getKey());
        activityInstanceData.setProcessDefinitionName(processDefinitionData.getName());

        String processInstanceId = activityInstance.getProcessInstanceId();
        ProcessInstanceData processInstanceData = bprocRuntimeService.createProcessInstanceDataQuery()
                .processInstanceId(processInstanceId)
                .singleResult();


        activityInstanceData.setStartTime(processInstanceData.getStartTime());
        activityInstanceData.setBusinesskey(processInstanceData.getBusinessKey());
        activityInstanceData.setProcessversion(processInstanceData.getProcessDefinitionVersion());

        String executionId = activityInstance.getExecutionId();

        try {

            activityInstanceData.setArchive((String) bprocRuntimeService.getVariable(executionId, "archive"));
            activityInstanceData.setInvoicenumber((String) bprocRuntimeService.getVariable(executionId, "invoicenumber"));
            activityInstanceData.setVendornumber((String) bprocRuntimeService.getVariable(executionId, "vendno"));

        } catch (RuntimeException re) {

        }

        return activityInstanceData;
    }
}