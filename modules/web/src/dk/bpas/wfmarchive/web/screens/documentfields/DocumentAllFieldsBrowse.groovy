package dk.bpas.wfmarchive.web.screens.documentfields

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_DocumentAllFields.browse")
@UiDescriptor("document-all-fields-browse.xml")
@LookupComponent("documentFieldsTable")
class DocumentAllFieldsBrowse extends StandardLookup<DocumentFields> {

    @Inject
    CollectionLoader<DocumentFields> documentFieldsCollectionDl

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        documentFieldsCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
        documentFieldsCollectionDl.load()

    }


}