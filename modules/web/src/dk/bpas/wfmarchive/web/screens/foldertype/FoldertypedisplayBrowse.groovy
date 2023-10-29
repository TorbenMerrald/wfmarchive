package dk.bpas.wfmarchive.web.screens.foldertype

import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.cuba.core.global.Security
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.GroupTable
import com.haulmont.cuba.gui.components.actions.BaseAction
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import com.haulmont.cuba.security.global.UserSession
import dk.bpas.wfmarchive.config.WfmArchiveConfig
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.folderkeys.FolderKeysNoOrgBrowse
import dk.bpas.wfmarchive.web.screens.folderkeys.FolderKeysUserBrowse
import org.slf4j.Logger

import javax.inject.Inject
import javax.inject.Named

@UiController("wfmarchive_Foldertypedisplay.browse")
@UiDescriptor("foldertypedisplay-browse.xml")
@LookupComponent("foldertypeTable")
class FoldertypedisplayBrowse extends StandardLookup<Foldertype> {

    @Inject
    Logger log
    @Inject
    Screens screens
    @Inject
    ScreenBuilders screenBuilders
    @Inject
    GroupTable<Foldertype> foldertypeTable

    @Named("foldertypeTable.keysAction")
    BaseAction foldertypeTableKeysAction
    @Inject
    CollectionLoader<Foldertype> foldertypeCollectionDl
    @Inject
    DatabaseService databaseService
    @Inject
    WfmArchiveConfig wfmArchiveConfig
    @Inject
    TenantProvider tenantProvider
    @Inject
    UserSession userSession
    @Inject
    Security security

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        if (security.isSpecificPermitted("folder.isAllowFolderBrowse")) {
            foldertypeCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
            foldertypeCollectionDl.load()
            foldertypeTable.setItemClickAction(foldertypeTableKeysAction)
        } else {
            foldertypeTable.visible = false
        }

    }

    @Subscribe("foldertypeTable.keysAction")
    void onFoldertypeTableKeysAction(Action.ActionPerformedEvent event) {

        if (wfmArchiveConfig.displayOrganization) {
            FolderKeysUserBrowse folderKeysUserBrowse = screens.create(FolderKeysUserBrowse.class)
            folderKeysUserBrowse.selectedFoldertype = foldertypeTable.getSingleSelected()
            screens.show(folderKeysUserBrowse)
        } else {
            FolderKeysNoOrgBrowse folderKeysNoOrgUserBrowse = screens.create(FolderKeysNoOrgBrowse.class)
            folderKeysNoOrgUserBrowse.selectedFoldertype = foldertypeTable.getSingleSelected()
            folderKeysNoOrgUserBrowse.tenantId = tenantProvider.getCurrentUserTenantId()
            screens.show(folderKeysNoOrgUserBrowse)
        }

    }


}