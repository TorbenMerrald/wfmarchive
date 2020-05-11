package dk.bpas.wfmarchive.web.screens.foldertype

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Foldertype

@UiController("wfmarchive_Foldertype.edit")
@UiDescriptor("foldertype-edit.xml")
@EditedEntityContainer("foldertypeDc")
@LoadDataBeforeShow
class FoldertypeEdit extends StandardEditor<Foldertype> {
}