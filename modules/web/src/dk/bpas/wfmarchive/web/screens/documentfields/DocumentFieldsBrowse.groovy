package dk.bpas.wfmarchive.web.screens.documentfields

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import org.slf4j.Logger

import javax.inject.Inject

@UiController("wfmarchive_DocumentFields.browse")
@UiDescriptor("document-fields-browse.xml")
@LookupComponent("documentFieldsesTable")
class DocumentFieldsBrowse extends StandardLookup<DocumentFields> {

    @Inject
    Logger log

    DocumentType documentType
    Boolean requiredField

    @Inject
    CollectionLoader<DocumentFields> documentFieldsesDl

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        documentFieldsesDl.setParameter("documenttype", documentType)
        if (requiredField) {
            documentFieldsesDl.setParameter("requiredfield", requiredField)
        }

        documentFieldsesDl.load()

    }


}