package dk.bpas.wfmarchive.web.screens.rest

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.cuba.core.app.FileStorageService
import com.haulmont.cuba.core.app.importexport.EntityImportExportService
import com.haulmont.cuba.core.entity.FileDescriptor
import com.haulmont.cuba.core.global.*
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
import dk.bpas.wfmarchive.entity.Rest
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.JsonImportService
import groovy.util.logging.Slf4j

import javax.inject.Inject

@Slf4j
@UiController("wfmarchive_Rest.browse")
@UiDescriptor("rest-browse.xml")
@LookupComponent("restTable")
@LoadDataBeforeShow
class RestBrowse extends StandardLookup<Rest> {


    @Inject
    CollectionLoader<Rest> restCollectionDl

    @Inject
    DatabaseService databaseService
    @Inject
    EntityImportExportService entityImportExportService
    @Inject
    GroupTable<Rest> restTable
    @Inject
    ViewRepository viewRepository
    @Inject
    ExportDisplay exportDisplay
    @Inject
    Metadata metadata

    private FileDescriptor fileDescriptor;
    @Inject
    FileStorageService fileStorageService
    @Inject
    FileUploadingAPI fileUploadingAPI
    @Inject
    DataManager dataManager

    @Inject
    private Screens screens
    @Inject
    MultiTenancyTools multiTenancyTools
    @Inject
    Notifications notifications
    @Inject
    Messages messages
    @Inject
    JsonImportService jsonImportService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        Database database = databaseService.getCurrentDatabase()

        restCollectionDl.setParameter("database", database)
        restCollectionDl.load()

    }

    @Subscribe("exportBtn")
    void onExportBtnClick(Button.ClickEvent event) {

        def restSelected = restTable.getSelected()

        if (restSelected) {
            try {
                View view = viewRepository.getView(Rest.class, "rest-view")
                def json = entityImportExportService.exportEntitiesToJSON(restSelected, view)

                // Convert JSON to bytes
                byte[] jsonBytes = json.getBytes("UTF-8")

                exportDisplay.show(new ByteArrayDataProvider(jsonBytes),
                        "rest_export_${restSelected.name}.json",
                        ExportFormat.JSON)


            } catch (IOException e) {
                throw new RuntimeException("Error exporting Rest entity to JSON", e)
            }
        } else {
            notifications.create().withCaption("Information").withDescription(messages.formatMessage(RestBrowse.class, "selectRest")).withType(Notifications.NotificationType.HUMANIZED).show()
        }
    }

    @Subscribe("importBtn")
    void onImportBtnClick(Button.ClickEvent event) {

        // Create and show the file upload dialog
        FileUploadDialog dialog = (FileUploadDialog) screens.create("fileUploadDialog", OpenMode.DIALOG);

        dialog.addCloseWithCommitListener {
            UUID fileId = dialog.getFileId()
            File file = fileUploadingAPI.getFile(fileId) // Retrieve the uploaded file
            // Import rest settings from the json file
            jsonImportService.importRestFromJson(file.absolutePath, multiTenancyTools.currentUserTenantId, databaseService.getCurrentDatabase().name)
            // Refresh the screen after import
            restCollectionDl.load()
        }

        screens.show(dialog)

    }
}