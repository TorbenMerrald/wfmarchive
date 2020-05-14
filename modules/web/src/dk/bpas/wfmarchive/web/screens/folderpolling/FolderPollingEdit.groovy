package dk.bpas.wfmarchive.web.screens.folderpolling

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FolderPolling
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_FolderPolling.edit")
@UiDescriptor("folder-polling-edit.xml")
@EditedEntityContainer("folderPollingDc")
@LoadDataBeforeShow
class FolderPollingEdit extends StandardEditor<FolderPolling> {

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onInitEntity(InitEntityEvent<DocumentType> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }


}