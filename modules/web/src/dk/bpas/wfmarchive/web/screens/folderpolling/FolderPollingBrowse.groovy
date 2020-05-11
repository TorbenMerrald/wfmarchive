package dk.bpas.wfmarchive.web.screens.folderpolling

import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FolderPolling
import dk.bpas.wfmarchive.service.CamelService

import javax.inject.Inject

@UiController("wfmarchive_FolderPolling.browse")
@UiDescriptor("folder-polling-browse.xml")
@LookupComponent("folderPollingsTable")
@LoadDataBeforeShow
class FolderPollingBrowse extends StandardLookup<FolderPolling> {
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
}