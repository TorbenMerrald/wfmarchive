package dk.bpas.wfmarchive.web.screens.jobdata;

import com.haulmont.addon.bproc.entity.JobData;
import com.haulmont.addon.bproc.entity.ProcessDefinitionData;
import com.haulmont.addon.bproc.entity.ProcessInstanceData;
import com.haulmont.addon.bproc.query.DeadLetterJobDataQuery;
import com.haulmont.addon.bproc.service.BprocManagementService;
import com.haulmont.addon.bproc.service.BprocRepositoryService;
import com.haulmont.addon.bproc.service.BprocRuntimeService;
import com.haulmont.addon.bproc.web.screens.job.JobDataEdit;
import com.haulmont.addon.bproc.web.screens.processinstance.ProcessInstanceEdit;
import com.haulmont.cuba.gui.ScreenBuilders;
import com.haulmont.cuba.gui.components.Action;
import com.haulmont.cuba.gui.components.Table;
import com.haulmont.cuba.gui.model.CollectionContainer;
import com.haulmont.cuba.gui.screen.*;

import javax.inject.Inject;
import java.util.Collection;
import java.util.Set;

@UiController("bproc_JobData.browse")
@UiDescriptor("job-data-browse.xml")
@LookupComponent("jobDatasTable")
@LoadDataBeforeShow
public class JobDataBrowse extends StandardLookup<JobData> {

    @Inject
    private BprocManagementService bprocManagementService;

    @Inject
    private BprocRuntimeService bprocRuntimeService;

    @Inject
    private BprocRepositoryService bprocRepositoryService;

    @Inject
    private CollectionContainer<JobData> jobDatasDc;

    @Inject
    private ScreenBuilders screenBuilders;

    @Inject
    private Table<JobData> jobDatasTable;

    @Subscribe
    public void onBeforeShow(BeforeShowEvent event) {
        loadData();
    }

    private void loadData() {
        DeadLetterJobDataQuery query = bprocManagementService.createDeadLetterJobDataQuery();
        jobDatasDc.setItems(query.list());
    }

    @Install(to = "jobDatasTable.processDefinitionKey", subject = "valueProvider")
    private Object jobDatasTableProcessDefinitionKeyValueProvider(JobData jobData) {
        ProcessDefinitionData processDefinitionData = bprocRepositoryService.getProcessDefinitionById(jobData.getProcessDefinitionId());
        return processDefinitionData != null ? processDefinitionData.getKey() : "";
    }

    @Subscribe("jobDatasTable.manageFailedJob")
    public void onJobDatasTableManageFailedJob(Action.ActionPerformedEvent event) {

        screenBuilders.editor(jobDatasTable)
                .withOpenMode(OpenMode.DIALOG)
                .withScreenClass(JobDataEdit.class)
                .withAfterCloseListener(afterScreenCloseEvent -> {
                    if (afterScreenCloseEvent.getCloseAction() == WINDOW_COMMIT_AND_CLOSE_ACTION) {
                        loadData();
                    }
                })
                .build()
                .show();
    }

    @Subscribe("jobDatasTable.moveToExecutableJob")
    public void onJobDatasTableMoveToExecutableJob(Action.ActionPerformedEvent event) {

        Set<JobData> processInstanceList = jobDatasTable.getSelected();

        for (JobData jobData:  processInstanceList) {
            bprocManagementService.moveDeadLetterJobToExecutableJob(jobData.getId());
        }

        jobDatasTable.refresh();

    }

    @Subscribe("jobDatasTable.openProcessInstance")
    public void onJobDatasTableOpenProcessInstance(Action.ActionPerformedEvent event) {
        String processInstanceId = jobDatasTable.getSingleSelected().getProcessInstanceId();
        ProcessInstanceData processInstanceData = bprocRuntimeService.createProcessInstanceDataQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
        screenBuilders.editor(ProcessInstanceData.class, this)
                .withOpenMode(OpenMode.THIS_TAB)
                .withScreenClass(ProcessInstanceEdit.class)
                .editEntity(processInstanceData)
                .build()
                .show();
    }
}