package dk.bpas.wfmarchive.web.screens.documenttype

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.components.GroupTable
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.documentfields.DocumentAllFieldsBrowse

import javax.inject.Inject

@UiController("wfmarchive_DocumentType.browse")
@UiDescriptor("document-type-browse.xml")
@LookupComponent("documentTypeTable")
class DocumentTypeBrowse extends StandardLookup<DocumentType> {


    @Inject
    CollectionLoader<DocumentType> documentTypeCollectionDl
    @Inject
    DatabaseService databaseService
    @Inject
    GroupTable<DocumentType> documentTypeTable
    @Inject
    ScreenBuilders screenBuilders

    @Subscribe("documentTypeTableVerifyAllFieldsBtn")
    void onDocumentTypeTableVerifyAllFieldsBtnClick(Button.ClickEvent event) {
        screenBuilders.screen(this)
                .withScreenClass(DocumentAllFieldsBrowse.class)
                .build()
                .show()
    }

    @Subscribe("documentTypeTable.create")
    void onDocumentTypeTableCreate(Action.ActionPerformedEvent event) {

        screenBuilders.editor(documentTypeTable)
                .newEntity()
                .withInitializer({documentType ->
                    documentType.database = databaseService.getCurrentDatabase()
                })
                .build()
                .show()

    }


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        documentTypeCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
        documentTypeCollectionDl.load()

    }


}