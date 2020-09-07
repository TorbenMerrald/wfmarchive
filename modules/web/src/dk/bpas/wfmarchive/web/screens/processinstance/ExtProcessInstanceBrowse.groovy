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
}