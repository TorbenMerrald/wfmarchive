package dk.bpas.wfmarchive.web.screens.processinstance;

import com.haulmont.addon.bproc.entity.ProcessInstanceData
import com.haulmont.addon.bproc.service.BprocFormService
import com.haulmont.addon.bproc.service.BprocManagementService
import com.haulmont.cuba.gui.Dialogs
import com.haulmont.cuba.gui.Notifications;
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.app.core.inputdialog.DialogActions
import com.haulmont.cuba.gui.app.core.inputdialog.InputDialog
import com.haulmont.cuba.gui.app.core.inputdialog.InputParameter;
import com.haulmont.cuba.gui.components.Action;
import com.haulmont.cuba.gui.components.DataGrid;
import com.haulmont.cuba.gui.screen.Subscribe;
import com.haulmont.cuba.gui.screen.UiController;
import com.haulmont.cuba.gui.screen.UiDescriptor;
import com.haulmont.addon.bproc.web.screens.processinstance.ProcessInstanceBrowse;
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.document.Document
import groovy.util.logging.Slf4j;

import javax.inject.Inject;

@Slf4j
@UiController("ext-bproc_ProcessInstanceData.browse")
@UiDescriptor("ext-process-instance-browse.xml")
public class ExtProcessInstanceBrowse extends ProcessInstanceBrowse {
    @Inject
    private Screens screens;

    @Inject
    protected DataGrid<ProcessInstanceData> processInstancesTable
    @Inject
    DatabaseService databaseService
    @Inject
    Dialogs dialogs
    @Inject
    Notifications notifications

    @Subscribe("processInstancesTable.displayDocument")
    public void onProcessInstancesTableDisplayDocument(Action.ActionPerformedEvent event) {

        Document screen = screens.create(Document.class)
        ProcessInstanceData processInstanceData = processInstancesTable.getSingleSelected()

        if (processInstanceData) {
            screen.database = databaseService.getCurrentDatabase().name
            screen.id = processInstanceData.businessKey

            log.info("Starting display document screen with database: ${screen.database} and id: ${screen.id}")

            screens.show(screen)
        }

    }

    @Subscribe("processInstancesTable.deleteProcessInstance")
    void onProcessInstancesTableDeleteProcessInstance(Action.ActionPerformedEvent event) {

        ProcessInstanceData processInstanceData = processInstancesTable.getSingleSelected()

        if (processInstanceData) {

            dialogs.createInputDialog(this)
                    .withCaption("Do you want to delete this process instance?")
                    .withParameters(
                            InputParameter.stringParameter("deletioncause").withCaption("Why?")
                                    )

                    .withActions(DialogActions.OK_CANCEL)
                    .withCloseListener({closeEvent ->
                        if (closeEvent.getCloseAction().equals(InputDialog.INPUT_DIALOG_OK_ACTION)) {
                            String deletioncause = closeEvent.getValue("deletioncause");

                            bprocRuntimeService.deleteProcessInstance(processInstanceData.id, deletioncause)

                            notifications.create()
                                    .withCaption("Process instance was deleted")
                                    .show();
                        }
                    })
                    .show();
        }


    }



}