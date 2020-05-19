package dk.bpas.wfmarchive.web.screens.documenttype

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType

@UiController("wfmarchive_DocumentType.browse")
@UiDescriptor("document-type-browse.xml")
@LookupComponent("documentTypeTable")
@LoadDataBeforeShow
class DocumentTypeBrowse extends StandardLookup<DocumentType> {
}