package dk.bpas.wfmarchive.web.screens.documenttype

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType

@UiController("wfmarchive_DocumentType.edit")
@UiDescriptor("document-type-edit.xml")
@EditedEntityContainer("documentTypeDc")
@LoadDataBeforeShow
class DocumentTypeEdit extends StandardEditor<DocumentType> {


}