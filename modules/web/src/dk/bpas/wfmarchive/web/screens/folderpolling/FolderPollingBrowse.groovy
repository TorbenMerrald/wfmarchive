package dk.bpas.wfmarchive.web.screens.folderpolling

import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FolderPolling
import dk.bpas.wfmarchive.service.CamelService
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_FolderPolling.browse")
@UiDescriptor("folder-polling-browse.xml")
@LookupComponent("folderPollingsTable")
class FolderPollingBrowse extends StandardLookup<FolderPolling> {

    @Inject
    DatabaseService databaseService
    @Inject
    CollectionLoader<FolderPolling> folderPollingsDl

    @Subscribe("folderPollingsTable.start")
    void onFolderPollingsTableStart(Action.ActionPerformedEvent event) {
       camelService.start()
    }
    @Inject
    CamelService camelService

    @Subscribe("folderPollingsTable.stop")
    void onFolderPollingsTableStop(Action.ActionPerformedEvent event) {
        camelService.stop()
    }

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        Database database = databaseService.getCurrentDatabase()
        folderPollingsDl.setParameter("database", database)
        folderPollingsDl.load()
    }
}