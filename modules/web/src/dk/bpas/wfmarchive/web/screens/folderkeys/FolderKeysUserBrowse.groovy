package dk.bpas.wfmarchive.web.screens.folderkeys

import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.components.Table
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.web.screens.Documents

import javax.inject.Inject

@UiController("wfmarchive_FolderKeysUser.browse")
@UiDescriptor("folder-keys-user-browse.xml")
@LookupComponent("folderKeysTable")
class FolderKeysUserBrowse extends StandardLookup<FolderKeys> {



    @Subscribe("folderKeysTable")
    void onFolderKeysTableSelection(DataGrid.SelectionEvent<FolderKeys> event) {
        Documents screen = screens.create(Documents.class, OpenMode.DIALOG)
        screen.selectedFoldertype = event.getSelected()[0]
        screens.show(screen)
    }


    @Inject
    Screens screens

    @Inject
    DataGrid<FolderKeys> folderKeysTable

    Foldertype selectedFoldertype

    @Inject
    CollectionLoader<FolderKeys> folderKeysCollectionDl

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        folderKeysCollectionDl.setParameter("foldertype", selectedFoldertype)
        folderKeysCollectionDl.load()
    }




}