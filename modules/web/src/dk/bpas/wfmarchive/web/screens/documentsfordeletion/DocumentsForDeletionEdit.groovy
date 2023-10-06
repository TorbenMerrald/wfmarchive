package dk.bpas.wfmarchive.web.screens.documentsfordeletion

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentsForDeletion

@UiController("wfmarchive_DocumentsForDeletion.edit")
@UiDescriptor("documents-for-deletion-edit.xml")
@EditedEntityContainer("documentsForDeletionDc")
@LoadDataBeforeShow
class DocumentsForDeletionEdit extends StandardEditor<DocumentsForDeletion> {
}