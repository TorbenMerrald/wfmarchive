package dk.bpas.wfmarchive.web.screens.folderkeys

import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.components.actions.BaseAction
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.documents.Documents
import org.slf4j.Logger

import javax.inject.Inject
import javax.inject.Named

@UiController("wfmarchive_FolderKeysUser.browse")
@UiDescriptor("folder-keys-user-browse.xml")
@LookupComponent("folderKeysTable")
class FolderKeysUserBrowse extends StandardLookup<FolderKeys> {

    @Inject
    Screens screens

    @Inject
    DataGrid<FolderKeys> folderKeysTable

    public Foldertype selectedFoldertype

    @Inject
    CollectionLoader<FolderKeys> folderKeysCollectionDl
    @Inject
    Logger log
    @Inject
    DataManager dataManager
    @Named("folderKeysTable.selectKey")
    BaseAction folderKeysTableSelectKey
    @Inject
    DatabaseService databaseService
    @Inject
    TenantProvider tenantProvider

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        folderKeysTable.setItemClickAction(folderKeysTableSelectKey)

        folderKeysCollectionDl.setParameter("foldertype", selectedFoldertype)
        folderKeysCollectionDl.load()

        this.window.setCaption(selectedFoldertype.name)

    }

    @Subscribe("folderKeysTable.selectKey")
    void onFolderKeysTableSelectKey(Action.ActionPerformedEvent event) {

        // Documents screen = screens.create(Documents.class)
        Documents screen = screens.create(Documents.class)
        FolderKeys folderKeys = folderKeysTable.getSingleSelected()
        screen.tenant = tenantProvider.currentUserTenantId
        screen.database = selectedFoldertype.database.name
        screen.view = selectedFoldertype.name
        String name = selectedFoldertype.name
        String organization
        if (folderKeys.organization) {
            organization = folderKeys.organization.externalkey
        } else {
            organization = "null"
        }
        String key = folderKeys.key
        screen.filterObject = ['maps.name': name, 'maps.org': organization, 'maps.key': key]
        screen.caption = folderKeys.key

        screens.show(screen)

    }


}