package dk.bpas.wfmarchive.web.screens.folderpolling

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FolderPolling

@UiController("wfmarchive_FolderPolling.browse")
@UiDescriptor("folder-polling-browse.xml")
@LookupComponent("folderPollingTable")
@LoadDataBeforeShow
class FolderPollingBrowse extends StandardLookup<FolderPolling> {
}