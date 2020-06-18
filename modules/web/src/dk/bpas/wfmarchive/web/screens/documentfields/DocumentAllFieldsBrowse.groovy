package dk.bpas.wfmarchive.web.screens.documentfields

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentFields

@UiController("wfmarchive_DocumentAllFields.browse")
@UiDescriptor("document-all-fields-browse.xml")
@LookupComponent("documentFieldsTable")
@LoadDataBeforeShow
class DocumentAllFieldsBrowse extends StandardLookup<DocumentFields> {
}