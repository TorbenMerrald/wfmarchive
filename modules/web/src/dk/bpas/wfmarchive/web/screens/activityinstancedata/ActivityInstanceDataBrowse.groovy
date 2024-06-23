package dk.bpas.wfmarchive.web.screens.activityinstancedata

import com.haulmont.addon.bproc.entity.ProcessInstanceData
import com.haulmont.addon.bproc.service.BprocRuntimeService
import com.haulmont.addon.bproc.web.screens.processinstance.ProcessInstanceEdit
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.GroupTable
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ActivityInstanceData
import dk.bpas.wfmarchive.service.ActivityInstanceDataService
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.document.Document
import groovy.util.logging.Slf4j

import javax.inject.Inject

@Slf4j
@UiController("wfmarchive_ActivityInstanceData.browse")
@UiDescriptor("activity-instance-data-browse.xml")
@LookupComponent("activityInstanceDatasTable")
@LoadDataBeforeShow
public class ActivityInstanceDataBrowse extends StandardLookup<ActivityInstanceData> {

    @Inject
    Notifications notifications

    @Subscribe("activityInstanceDatasTable.refresh")
    void onActivityInstanceDatasTableRefresh(Action.ActionPerformedEvent event) {
        loadData()
    }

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
    @Inject
    private Screens screens;
    @Inject
    DatabaseService databaseService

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

    @Subscribe("activityInstanceDatasTable.displayDocument")
    public void onActivityInstanceDatasTableDisplayDocument(Action.ActionPerformedEvent event) {

        Document screen = screens.create(Document.class);
        ActivityInstanceData activityInstanceData = activityInstanceDatasTable.getSingleSelected();

        if (activityInstanceData) {
            screen.database = databaseService.getCurrentDatabase().name
            if (activityInstanceData.businesskey) {
                screen.id = activityInstanceData.businesskey

                log.info("Starting display document screen with database: ${screen.database} and id: ${screen.id}")

                screens.show(screen)
            } else {
                notifications.create(Notifications.NotificationType.HUMANIZED).withCaption("Unable to display document without a businesskey").show()
            }

        }

    }


}
