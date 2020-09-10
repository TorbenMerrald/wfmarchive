package dk.bpas.wfmarchive.web.screens.foldertype

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.SortOrderEnum
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Foldertype.edit")
@UiDescriptor("foldertype-edit.xml")
@EditedEntityContainer("foldertypeDc")
@LoadDataBeforeShow
class FoldertypeEdit extends StandardEditor<Foldertype> {

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onInitEntity(InitEntityEvent<Foldertype> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
        event.getEntity().sort = SortOrderEnum.DESCENDING
    }


}