package dk.bpas.wfmarchive.web.screens.folderpolling

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FolderPolling

@UiController("wfmarchive_FolderPolling.edit")
@UiDescriptor("folder-polling-edit.xml")
@EditedEntityContainer("folderPollingDc")
@LoadDataBeforeShow
class FolderPollingEdit extends StandardEditor<FolderPolling> {

    @Subscribe
    void onInitEntity(InitEntityEvent<FolderPolling> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }


}