package dk.bpas.wfmarchive.web.screens.documentfields

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentFields

@UiController("wfmarchive_DocumentFields.browse")
@UiDescriptor("document-fields-browse.xml")
@LookupComponent("documentFieldsesTable")
@LoadDataBeforeShow
class DocumentFieldsBrowse extends StandardLookup<DocumentFields> {
}