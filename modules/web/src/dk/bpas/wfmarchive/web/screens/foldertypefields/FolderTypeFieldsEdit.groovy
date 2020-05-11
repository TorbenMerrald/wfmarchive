package dk.bpas.wfmarchive.web.screens.foldertypefields

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FolderTypeFields

@UiController("wfmarchive_FolderTypeFields.edit")
@UiDescriptor("folder-type-fields-edit.xml")
@EditedEntityContainer("folderTypeFieldsDc")
@LoadDataBeforeShow
class FolderTypeFieldsEdit extends StandardEditor<FolderTypeFields> {
}