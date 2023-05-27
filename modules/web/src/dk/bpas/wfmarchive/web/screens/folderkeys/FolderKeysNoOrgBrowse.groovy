package dk.bpas.wfmarchive.web.screens.folderkeys

import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataLoadContext
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.components.TextInputField
import com.haulmont.cuba.gui.components.actions.BaseAction
import com.haulmont.cuba.gui.model.DataComponents
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.model.KeyValueCollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.FolderKeysService
import dk.bpas.wfmarchive.web.screens.documents.Documents
import org.slf4j.Logger

import javax.inject.Inject
import javax.inject.Named

@UiController("wfmarchive_FolderKeysNoOrg.browse")
@UiDescriptor("folder-keys-user-noorg-browse.xml")
@LookupComponent("folderKeysTable")
class FolderKeysNoOrgBrowse extends StandardLookup<KeyValueEntity> {


    @Inject
    Screens screens

    @Inject
    DataGrid<KeyValueEntity> folderKeysTable

    public String tenantId
    public Foldertype selectedFoldertype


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
    @Inject
    FolderKeysService folderKeysService
    @Inject
    KeyValueCollectionContainer folderKeysCollectionDc
    @Inject
    KeyValueCollectionLoader folderKeysCollectionDl

    @Inject
    private DataComponents dataComponents;
    @Inject
    TextField<String> keyField
    @Inject
    TextField<String> descriptionField
    @Inject
    TextField<String> currentKeyValue
    @Inject
    TextField<String> currentDescriptionValue

    @Subscribe
    void onInit(InitEvent event) {

        folderKeysCollectionDc.addProperty("key", String.class)
        folderKeysCollectionDc.addProperty("description", String.class)
        folderKeysCollectionDc.setItems(new ArrayList<>())

        folderKeysTable.addColumn("key", folderKeysCollectionDc.getEntityMetaClass().getPropertyPath("key"))
        folderKeysTable.addColumn("description", folderKeysCollectionDc.getEntityMetaClass().getPropertyPath("description"))

        keyField.setValue("")
        descriptionField.setValue("")
    }

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        folderKeysTable.setItemClickAction(folderKeysTableSelectKey)

        folderKeysCollectionDl.setParameter("tenantId", tenantId)
        folderKeysCollectionDl.setParameter("foldertype", selectedFoldertype)

        log.debug("Before loading folderkeys for foldertype: " + selectedFoldertype.toString())
        folderKeysCollectionDl.load()
        log.debug("*** LOADED FOLDERKEYS ***")

        this.window.setCaption(selectedFoldertype.name)

    }

    @Subscribe("keyField")
    void onKeyFieldTextChange(TextInputField.TextChangeEvent event) {

        currentKeyValue.setValue(event.getText())

        folderKeysCollectionDl.load()

        // Select the first row in the grid, but wait until the screen has actually loaded
        Iterator<KeyValueEntity> iterator = folderKeysCollectionDc.getItems().iterator()
        if (iterator.hasNext()) {
            folderKeysTable.setSelected(iterator.next())
            folderKeysTable.scrollToStart()
        }


    }

    @Subscribe("descriptionField")
    void onDescriptionFieldTextChange(TextInputField.TextChangeEvent event) {
        currentDescriptionValue.setValue(event.getText())

        folderKeysCollectionDl.load()

        // Select the first row in the grid, but wait until the screen has actually loaded
        Iterator<KeyValueEntity> iterator = folderKeysCollectionDc.getItems().iterator()
        if (iterator.hasNext()) {
            folderKeysTable.setSelected(iterator.next())
            folderKeysTable.scrollToStart()
        }

    }


    @Subscribe("folderKeysTable.selectKey")
    void onFolderKeysTableSelectKey(Action.ActionPerformedEvent event) {

        // Documents screen = screens.create(Documents.class)
        Documents screen = screens.create(Documents.class)
        KeyValueEntity folderKeys = (KeyValueEntity) folderKeysTable.getSingleSelected()
        screen.tenant = tenantProvider.currentUserTenantId
        screen.database = selectedFoldertype.database.name
        screen.view = selectedFoldertype.name
        String name = selectedFoldertype.name
        String organization = "null"
        String key = folderKeys.getValue("key").toString()
        screen.filterObject = ['maps.name': name, 'maps.org': organization, 'maps.key': key]
        screen.caption = folderKeys.getValue("description").toString()

        screens.show(screen)

    }

    @Install(to = "folderKeysTable", subject = "rowsCountTotalCountDelegate")
    private Long folderKeysTableRowsCountTotalCountDelegate(DataLoadContext dataLoadContext) {
        return folderKeysService.getFolderKeysCount(tenantId, selectedFoldertype, currentKeyValue.getValue(), currentDescriptionValue.getValue())
    }

    @Install(to = "folderKeysCollectionDl", target = Target.DATA_LOADER)
    protected List<KeyValueEntity> customersDlLoadDelegate(ValueLoadContext valueLoadContext) {
        return folderKeysService.getFolderKeys(tenantId, selectedFoldertype, folderKeysCollectionDl.firstResult, folderKeysCollectionDl.maxResults, currentKeyValue.getValue(), currentDescriptionValue.getValue())
    }


}