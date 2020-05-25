package dk.bpas.wfmarchive.web.screens.foldertype

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.components.Table
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.Mapping
import dk.bpas.wfmarchive.web.screens.folderkeys.FolderKeysUserBrowse
import dk.bpas.wfmarchive.web.screens.mappingfields.MappingFieldsEdit
import org.slf4j.Logger

import javax.inject.Inject

@UiController("wfmarchive_Foldertypedisplay.browse")
@UiDescriptor("foldertypedisplay-browse.xml")
@LookupComponent("foldertypeTable")
@LoadDataBeforeShow
class FoldertypedisplayBrowse extends StandardLookup<Foldertype> {
    @Inject
    Logger log
    @Inject
    Screens screens
    @Inject
    CollectionContainer<Foldertype> foldertypeCollectionDc
    @Inject
    ScreenBuilders screenBuilders

    @Subscribe("foldertypeTable")
    void onFoldertypeTableSelection1(DataGrid.SelectionEvent<Foldertype> event) {
        Foldertype item = foldertypeCollectionDc.getItem()

        FolderKeysUserBrowse screen = screenBuilders.screen(this)
        .withOpenMode(OpenMode.NEW_TAB)
                .withScreenClass(FolderKeysUserBrowse.class)
                .build()


        screen.selectedFoldertype = event.getSelected()[0]

        screens.show(screen)
    }

}