package dk.bpas.wfmarchive.web.screens.documenttype

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_DocumentType.edit")
@UiDescriptor("document-type-edit.xml")
@EditedEntityContainer("documentTypeDc")
@LoadDataBeforeShow
class DocumentTypeEdit extends StandardEditor<DocumentType> {

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onInitEntity(InitEntityEvent<DocumentType> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }


}