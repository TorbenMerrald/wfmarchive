package dk.bpas.wfmarchive.web.screens.activityinstancedata;

import com.haulmont.addon.bproc.entity.ProcessInstanceData;
import com.haulmont.addon.bproc.service.BprocRuntimeService;
import com.haulmont.addon.bproc.web.screens.processinstance.ProcessInstanceEdit;
import com.haulmont.cuba.gui.ScreenBuilders;
import com.haulmont.cuba.gui.components.Action;
import com.haulmont.cuba.gui.components.GroupTable;
import com.haulmont.cuba.gui.model.CollectionContainer;
import com.haulmont.cuba.gui.screen.*;
import dk.bpas.wfmarchive.entity.ActivityInstanceData;
import dk.bpas.wfmarchive.service.ActivityInstanceDataService;

import javax.inject.Inject;
import java.util.List;

@UiController("wfmarchive_ActivityInstanceData.browse")
@UiDescriptor("activity-instance-data-browse.xml")
@LookupComponent("activityInstanceDatasTable")
@LoadDataBeforeShow
public class ActivityInstanceDataBrowse extends StandardLookup<ActivityInstanceData> {

    @Inject
    private ActivityInstanceDataService activityInstanceDataService;

    @Inject
    private ScreenBuilders screenBuilders;

    @Inject
    private GroupTable<ActivityInstanceData> activityInstanceDatasTable;

    @Inject
    private CollectionContainer<ActivityInstanceData> activityInstanceDatasDc;

    @Inject
    private BprocRuntimeService bprocRuntimeService;

    @Subscribe
    public void onBeforeShow(BeforeShowEvent event) {
        loadData();
    }

    private void loadData() {
        List<ActivityInstanceData> activityInstances = activityInstanceDataService.getActivityInstances();
        activityInstanceDatasDc.setItems(activityInstances);
    }

    @Subscribe("activityInstanceDatasTable.openProcessInstance")
    public void onActivityInstanceDatasTableOpenProcessInstance(Action.ActionPerformedEvent event) {
        String processInstanceId = activityInstanceDatasTable.getSingleSelected().getProcessInstanceId();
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
