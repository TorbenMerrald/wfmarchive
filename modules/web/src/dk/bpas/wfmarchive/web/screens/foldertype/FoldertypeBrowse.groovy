package dk.bpas.wfmarchive.web.screens.foldertype

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Foldertype

@UiController("wfmarchive_Foldertype.browse")
@UiDescriptor("foldertype-browse.xml")
@LookupComponent("foldertypesTable")
@LoadDataBeforeShow
class FoldertypeBrowse extends StandardLookup<Foldertype> {
}