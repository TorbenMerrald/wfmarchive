package dk.bpas.wfmarchive.web.screens.processinstance;

import com.haulmont.addon.bproc.entity.ProcessInstanceData;
import com.haulmont.cuba.gui.Screens;
import com.haulmont.cuba.gui.components.Action;
import com.haulmont.cuba.gui.components.DataGrid;
import com.haulmont.cuba.gui.screen.Subscribe;
import com.haulmont.cuba.gui.screen.UiController;
import com.haulmont.cuba.gui.screen.UiDescriptor;
import com.haulmont.addon.bproc.web.screens.processinstance.ProcessInstanceBrowse;
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.service.DatabaseService;
import dk.bpas.wfmarchive.web.screens.documents.Documents;

import javax.inject.Inject;

@UiController("ext-bproc_ProcessInstanceData.browse")
@UiDescriptor("ext-process-instance-browse.xml")
public class ExtProcessInstanceBrowse extends ProcessInstanceBrowse {
    @Inject
    private Screens screens;

    @Inject
    protected DataGrid<ProcessInstanceData> processInstancesTable
    @Inject
    DatabaseService databaseService

    @Subscribe("processInstancesTable.displayDocument")
    public void onProcessInstancesTableDisplayDocument(Action.ActionPerformedEvent event) {

        Documents screen = screens.create(Documents.class)
        ProcessInstanceData processInstanceData = processInstancesTable.getSingleSelected()

        if (processInstanceData) {
            screen.database = databaseService.getCurrentDatabase()
            screen.id = processInstanceData.businessKey
            screens.show(screen)
        }

    }
}