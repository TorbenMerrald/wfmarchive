package dk.bpas.wfmarchive.web.screens.rest

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Rest
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Rest.edit")
@UiDescriptor("rest-edit.xml")
@EditedEntityContainer("restDc")
@LoadDataBeforeShow
class RestEdit extends StandardEditor<Rest> {

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onInitEntity(InitEntityEvent<DocumentType> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }

}