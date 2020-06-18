package dk.bpas.wfmarchive.web.screens.documentfields

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentFields

@UiController("wfmarchive_DocumentFields.edit")
@UiDescriptor("document-fields-edit.xml")
@EditedEntityContainer("documentFieldsDc")
@LoadDataBeforeShow
class DocumentFieldsEdit extends StandardEditor<DocumentFields> {


}