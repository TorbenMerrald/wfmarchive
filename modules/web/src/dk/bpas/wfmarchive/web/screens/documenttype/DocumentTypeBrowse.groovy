package dk.bpas.wfmarchive.web.screens.documenttype

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import com.haulmont.cuba.security.global.UserSession
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_DocumentType.browse")
@UiDescriptor("document-type-browse.xml")
@LookupComponent("documentTypeTable")
class DocumentTypeBrowse extends StandardLookup<DocumentType> {

    @Inject
    CollectionLoader<DocumentType> documentTypeCollectionDl

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        Database database = databaseService.getCurrentDatabase()
        documentTypeCollectionDl.setParameter("database", database)
        documentTypeCollectionDl.load()
    }
}