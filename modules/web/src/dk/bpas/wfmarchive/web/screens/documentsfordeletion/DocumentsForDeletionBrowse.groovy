package dk.bpas.wfmarchive.web.screens.documentsfordeletion

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentsForDeletion

@UiController("wfmarchive_DocumentsForDeletion.browse")
@UiDescriptor("documents-for-deletion-browse.xml")
@LookupComponent("documentsForDeletionTable")
@LoadDataBeforeShow
class DocumentsForDeletionBrowse extends StandardLookup<DocumentsForDeletion> {
}