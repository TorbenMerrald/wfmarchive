package dk.bpas.wfmarchive.web.screens.restmapping

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.cuba.core.app.importexport.EntityImportExportService
import com.haulmont.cuba.core.app.importexport.EntityImportViewBuilderAPI
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.core.global.View
import com.haulmont.cuba.core.global.ViewRepository
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.app.core.file.FileUploadDialog
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.components.GroupTable
import com.haulmont.cuba.gui.export.ByteArrayDataProvider
import com.haulmont.cuba.gui.export.ExportDisplay
import com.haulmont.cuba.gui.export.ExportFormat
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import com.haulmont.cuba.gui.upload.FileUploadingAPI
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.RestMapping
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.JsonImportService

import javax.inject.Inject

@UiController("wfmarchive_RestMapping.browse")
@UiDescriptor("rest-mapping-browse.xml")
@LookupComponent("restMappingTable")
@LoadDataBeforeShow
class RestMappingBrowse extends StandardLookup<RestMapping> {


    @Inject
    DatabaseService databaseService
    @Inject
    CollectionLoader<RestMapping> restMappingCollectionDl
    @Inject
    GroupTable<RestMapping> restMappingTable
    @Inject
    ViewRepository viewRepository
    @Inject
    EntityImportViewBuilderAPI entityImportViewBuilderAPI
    @Inject
    EntityImportExportService entityImportExportService
    @Inject
    ExportDisplay exportDisplay
    @Inject
    Notifications notifications
    @Inject
    Messages messages
    @Inject
    Screens screens
    @Inject
    FileUploadingAPI fileUploadingAPI
    @Inject
    JsonImportService jsonImportService
    @Inject
    MultiTenancyTools multiTenancyTools

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        Database database = databaseService.getCurrentDatabase()
        restMappingCollectionDl.setParameter("database", database)
        restMappingCollectionDl.load()

    }

    @Subscribe("exportBtn")
    void onExportBtnClick(Button.ClickEvent event) {

        def restSelected = restMappingTable.getSelected()

        if (restSelected) {
            try {
                View view = viewRepository.getView(RestMapping.class, "restMappingJson-view")
                def json = entityImportExportService.exportEntitiesToJSON(restSelected, view)

                // Convert JSON to bytes
                byte[] jsonBytes = json.getBytes("UTF-8")

                exportDisplay.show(new ByteArrayDataProvider(jsonBytes),
                        "rest_mapping_export_${restSelected.name}.json",
                        ExportFormat.JSON)


            } catch (IOException e) {
                throw new RuntimeException("Error exporting Rest entity to JSON", e)
            }
        } else {
            notifications.create().withCaption(messages.formatMessage(RestMappingBrowse.class, "notificationInformation")).withDescription(messages.formatMessage(RestMappingBrowse.class, "selectRestMapping")).withType(Notifications.NotificationType.HUMANIZED).show()
        }
    }

    @Subscribe("importBtn")
    void onImportBtnClick(Button.ClickEvent event) {

        // Create and show the file upload dialog
        FileUploadDialog dialog = (FileUploadDialog) screens.create("fileUploadDialog", OpenMode.DIALOG);

        dialog.addCloseWithCommitListener {
            UUID fileId = dialog.getFileId()
            File file = fileUploadingAPI.getFile(fileId) // Retrieve the uploaded file
            try {
                // Import rest settings from the json file
                jsonImportService.importRestMappingFromJson(file.absolutePath, multiTenancyTools.currentUserTenantId, databaseService.getCurrentDatabase().name)
                // Refresh the screen after import
                restMappingCollectionDl.load()
                notifications.create()
                        .withCaption(messages.formatMessage(RestMappingBrowse.class, "notificationInformation"))
                        .withDescription(messages.formatMessage(RestMappingBrowse.class, "notificationJsonImported"))
                        .withType(Notifications.NotificationType.TRAY)
                        .show();
            } catch (Exception e) {
                // Display error message on the screen
                notifications.create()
                        .withCaption(messages.formatMessage(RestMappingBrowse.class, "notificationInformation"))
                        .withDescription(e.getMessage())
                        .withType(Notifications.NotificationType.HUMANIZED)
                        .show();
            }
        }

        screens.show(dialog)

    }
}