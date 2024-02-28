package dk.bpas.wfmarchive.web.screens.documents

import com.haulmont.addon.bproc.web.services.TenantUiHelper
import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.cuba.core.app.EmailService
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.*
import com.haulmont.cuba.gui.*
import com.haulmont.cuba.gui.components.*
import com.haulmont.cuba.gui.components.actions.BaseAction
import com.haulmont.cuba.gui.export.ByteArrayDataProvider
import com.haulmont.cuba.gui.export.ExportDisplay
import com.haulmont.cuba.gui.export.ExportFormat
import com.haulmont.cuba.gui.icons.CubaIcon
import com.haulmont.cuba.gui.icons.Icons
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.model.KeyValueCollectionLoader
import com.haulmont.cuba.gui.navigation.UrlParamsChangedEvent
import com.haulmont.cuba.gui.screen.*
import com.haulmont.cuba.gui.settings.Settings
import com.haulmont.cuba.web.gui.components.renderers.WebDateRenderer
import com.haulmont.cuba.web.gui.components.renderers.WebNumberRenderer
import com.vaadin.server.Page
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.config.MongoConfig
import dk.bpas.wfmarchive.config.WfmArchiveConfig
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.FolderTypeFields
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.pojo.MyStreamResource
import dk.bpas.wfmarchive.pojos.MongoTempDocument
import dk.bpas.wfmarchive.service.*
import dk.bpas.wfmarchive.web.DocumentsActionsBean
import dk.bpas.wfmarchive.web.screens.comments.CommentsScreen
import dk.bpas.wfmarchive.web.screens.fieldinfo.FieldinfoScreen
import groovy.json.JsonSlurper
import org.apache.commons.io.FilenameUtils
import org.slf4j.Logger

import javax.inject.Inject
import javax.inject.Named
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat

@Route(path = "documents", root = true)
@UiController("wfmarchive_Documents")
@UiDescriptor("Documents.xml")
// LoadDataBeforeShow giver en nullpointer fejl - Derfor disabled indtil videre
// @LoadDataBeforeShow
class Documents extends Screen {


    // Used when called in the application
    String tenant
    String database
    String view
    String caption
    String title

    @Inject
    BrowserFrame image

    @Inject
    KeyValueCollectionContainer documentsDc

    @Inject
    DataGrid documentsDataGrid

    @Inject
    MongoService mongoService

    @Inject
    TextField<String> tenantParam
    @Inject
    TextField<String> databaseParam
    @Inject
    TextField<String> filterParam
    @Inject
    TextField<String> keyParam
    @Inject
    TextField<String> searchParam

    @Inject
    Notifications notifications

    LinkedHashMap filterObject
    LinkedHashMap searchObject


    @Inject
    MongoConfig mongoConfig
    @Inject
    MessageBundle messageBundle
    @Inject
    GroupBoxLayout documentGroupBox
    @Inject
    Logger log
    @Inject
    UserSessionSource userSessionSource

    private DecimalFormat percentFormat
    @Inject
    KeyValueCollectionLoader documentsDl
    @Inject
    CustomControllerService customControllerService
    @Inject
    ArchiveService archiveService
    @Inject
    ISeriesConfig ISeriesConfig
    @Inject
    Messages messages
    @Inject
    Dialogs dialogs
    @Inject
    UiComponents uiComponents
    @Inject
    DataManager dataManager
    @Inject
    Security security

    @Named("documentsDataGrid.startonflow")
    BaseAction documentsDataGridStartonflow

    @Named("documentsDataGrid.documentcomments")
    BaseAction documentsDataGridDocumentcomments

    @Named("documentsDataGrid.flowstatus")
    BaseAction documentsDataGridFlowstatus

    @Named("documentsDataGrid.deletedocument")
    BaseAction documentsDataGridDeletedocument


    @Inject
    LookupField fieldPicker
    @Inject
    ExportDisplay exportDisplay
    @Inject
    Button downloadFile
    @Inject
    Screens screens
    @Inject
    ScreenBuilders screenBuilders
    @Inject
    Icons icons

    @Inject
    CollectionLoader<FolderTypeFields> folderTypeFieldsDl
    @Inject
    DatabaseService databaseService
    @Inject
    TenantProvider tenantProvider
    @Inject
    TenantUiHelper tenantUiHelper
    @Inject
    EmailService emailService
    @Inject
    WorkflowStatusService workflowStatusService
    @Inject
    DocumentsActionsBean documentsBean
    @Inject
    DocumentTypeService documentTypeService
    @Inject
    WfmArchiveConfig wfmArchiveConfig


/**
 * @return screen settings
 */


    /**
     * Applies screen settings to UI components.
     *
     * @param settings screen settings
     */
    @Override
    protected void applySettings(Settings settings) {
        super.applySettings(settings)
    }

    /**
     * Saves screen settings.*/
    @Override
    protected void saveSettings() {
        super.saveSettings()
    }

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        // If this screen is called through the folder display, then we are not able to get the parameters from the querystring
        if (tenant) {
            tenantParam.setValue(tenant)
        }

        // If this screen is called through the folder display, then we are not able to get the parameters from the querystring
        if (database) {
            databaseParam.setValue(database)
            if (view) keyParam.setValue(view)
            //  this.window.setCaption(title)
        }


/*

        if (security.isSpecificPermitted("document.isStartDocumentOnWorkflow")) {
            documentsDataGridStartonflow.setVisible(true)
        } else {
            documentsDataGridStartonflow.setVisible(false)
        }
*/

        if (security.isSpecificPermitted("document.isDeleteDocuments")) {
            documentsDataGridDeletedocument.setVisible(true)
        } else {
            documentsDataGridDeletedocument.setVisible(false)
        }

        // Feltet skal først vises hvis et søgefelt vælges
        searchParam.setVisible(false)

        // Id skal defineres udfra en keyParam i url, således at der kan være forskellige opsætninger
        String currentId = documentsDataGrid.getId()
        documentsDataGrid.setId(currentId + "-" + keyParam.getValue())


    }


    @Subscribe(id = "documentsDl", target = Target.DATA_LOADER)
    void onDocumentsDlPostLoad(KeyValueCollectionLoader.PostLoadEvent event) {
        try {
            // Start med IKKE at selecte nogen række
            // documentsDataGrid.setSelected(event.getLoadedEntities().first())
        } catch (RuntimeException re) {

        }
    }

    @Subscribe("fieldPicker")
    void onFieldPickerValueChange(HasValue.ValueChangeEvent event) {

        if (event.value) {
            searchParam.setVisible(true)
        } else {
            searchParam.setVisible(false)
            searchParam.setValue("")
        }

    }

    @Subscribe("searchParam")
    void onSearchParamTextChange(TextInputField.TextChangeEvent event) {

        def searchFilter = [:]

        if (event.getText().toString().trim() == "") {
            searchObject = searchFilter
        } else {

            searchFilter.put("metadata." + fieldPicker.getValue(), event.getText())

            searchObject = searchFilter
        }

        documentsDl.setFirstResult(0)
        documentsDl.load()

    }

    @Install(to = "documentsDataGrid.icon", subject = "columnGenerator")
    private Object documentsDataGridIconColumnGenerator(DataGrid.ColumnGeneratorEvent event) {
        return CubaIcon.valueOf(event.getItem().getValue("icon"))
    }

/*
    @Install(to = "rendererEntitiesTable.iconRenderer", subject = "columnGenerator")
    private Object rendererEntitiesTableIconRendererColumnGenerator(DataGrid.ColumnGeneratorEvent<RendererEntity> event) {
        return CubaIcon.valueOf("AMAZON");
    }

*/


    @Subscribe
    void onUrlParamsChanged(UrlParamsChangedEvent event) {

        try {

            String jsonEncoded = event.getParams().get("json")

            if (jsonEncoded) {

                String jsonTextDecoded = new String(Base64.getUrlDecoder().decode(jsonEncoded))

                log.debug(jsonTextDecoded)

                JsonSlurper jsonSlurper = new JsonSlurper()

                def json = jsonSlurper.parseText(jsonTextDecoded)

                log.debug(json.dump())

                def database = json.database
                if (!database) {
                    database = json.archive
                }
                def view = json.view
                def filter = json.filter

                databaseParam.setValue(database.toString())
                keyParam.setValue(view.toString())
                filterParam.setValue(filter.toMapString())
                searchParam.setValue("")

                log.info("Viewing document - json - Database ${database} - View ${view} - Filter - ${filterObject.toMapString()}")

                filterObject = filter

            } else {


                if (wfmArchiveConfig.isSetTenantToDefaultInFolderDisplay()) {
                    tenant = "default"
                } else {
                    tenant = event.getParams().get("tenant")
                }
                
                def database = event.getParams().get("database")
                if (!database) {
                    database = event.getParams().get("archive")
                }
                def view = event.getParams().get("view")
                def maps_name = event.getParams().get("maps_name")
                def maps_key = event.getParams().get("maps_key")
                this.caption = event.getParams().get("caption")

                if (this.caption) {
                    this.title = "${caption} ${maps_name}/${maps_key}"
                } else {
                    this.title = "${maps_name}/${maps_key}"
                }

                log.info("Tenant ${tenant}, Database/Archive: ${database}, View: ${view}")

                def filter = [:]
                event.getParams().each {param ->
                    if (!(param.key in ['tenant', 'archive', 'database', 'view'])) {
                        // Here we define the actual Mongo fieldnames
                        filter.put(param.key.replace('_', '.'), param.value)
                    }
                }

                log.debug("Filter: ${filter.toMapString()}")

                tenantParam.setValue(tenant)
                databaseParam.setValue(database)
                keyParam.setValue(view)
                filterParam.setValue(filter.toMapString())
                searchParam.setValue("")

                filterObject = filter

                log.info("Viewing document - Tenant ${tenant} - Database ${database} - Key ${view} - Filter - ${filterObject.toMapString()}")

            }

            //    if (!databaseService.isDatabaseValid(tenantParam.getValue(), databaseParam.getValue())) {
            //        throw new RuntimeException(messages.formatMessage(getClass(), "databaseNotValid", tenantParam.getValue(), databaseParam.getValue()))
            //    }


        } catch (RuntimeException ex) {

            notifications.create(Notifications.NotificationType.ERROR)
                    .withPosition(Notifications.Position.BOTTOM_RIGHT)
                    .withCaption(ex.getMessage())
                    .show();

        }


    }


    @Subscribe
    void onAfterShow(AfterShowEvent event) {

        try {

            if (database) {
                this.window.setCaption(title)
            } else {
                Page.getCurrent().setTitle(title)
            }


            if (!databaseService.isDatabaseValid(tenantParam.getValue(), databaseParam.getValue())) {
                throw new RuntimeException(messages.formatMessage(getClass(), "databaseNotValid", tenantParam.getValue(), databaseParam.getValue()))
            }

            Foldertype folderType = mongoService.getFolderTypeFromKey(tenantParam.getValue(), databaseParam.getValue(), keyParam.getValue())

            //   String sortField = folderType.sortfield


            // Undersøg hvilke felter der skal vises på skærmen

            int fieldNo
            fieldNo = 0


            def searchableFields = [:]

            List<KeyValueEntity> keyValueEntityList = []

            // Hent den rækkefølge som kolonnerne skal vises i
            mongoService.getFieldsFromKey(tenantParam.getValue(), databaseParam.getValue(), keyParam.getValue()).each {FolderTypeFields key ->

                fieldNo = fieldNo + 1

                KeyValueEntity fieldEntity = new KeyValueEntity()

                documentGroupBox.setCaption(folderType.description)

                def fieldname = key.fieldname

                switch (key.fieldtype) {
                    case FieldType.TEXT:
                        documentsDc.addProperty(fieldname, String.class)
                        documentsDataGrid.addColumn(fieldname, documentsDc.getEntityMetaClass().getPropertyPath(fieldname));
                        documentsDataGrid.getColumn(fieldname).setCaption(key.text)
                        documentsDataGrid.getColumn(fieldname).setSortable(false)


                        fieldEntity.setValue("name", fieldname)
                        fieldEntity.setValue("caption", key.text)
                        fieldEntity.setValue("type", key.fieldtype)
                        keyValueEntityList.add(fieldEntity)

                        searchableFields.put(key.text, fieldname)

                        break
                    case FieldType.DOUBLE:
                        documentsDc.addProperty(fieldname, Double.class)
                        documentsDataGrid.addColumn(fieldname, documentsDc.getEntityMetaClass().getPropertyPath(fieldname));
                        documentsDataGrid.getColumn(fieldname).setCaption(key.text)
                        documentsDataGrid.getColumn(fieldname).setSortable(false)
                        documentsDataGrid.getColumn(fieldname).setRenderer(new WebNumberRenderer(NumberFormat.getInstance(), ""));
                        break
                    case FieldType.AMOUNT:
                        documentsDc.addProperty(fieldname, Double.class)
                        documentsDataGrid.addColumn(fieldname, documentsDc.getEntityMetaClass().getPropertyPath(fieldname));
                        documentsDataGrid.getColumn(fieldname).setCaption(key.text)
                        documentsDataGrid.getColumn(fieldname).setSortable(false)
                        documentsDataGrid.getColumnNN(fieldname).setStyleProvider {
                            return "align-right"
                        }
                        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.GERMAN)
                        symbols.setGroupingSeparator('.' as char)
                        symbols.setDecimalSeparator(',' as char)
                        DecimalFormat currencyFormat = new DecimalFormat("#,##0.00", symbols);
                        documentsDataGrid.getColumn(fieldname).setRenderer(new WebNumberRenderer(currencyFormat, ""));
                        break
                    case FieldType.DATE:
                        documentsDc.addProperty(fieldname, Date.class)
                        documentsDataGrid.addColumn(fieldname, documentsDc.getEntityMetaClass().getPropertyPath(fieldname))
                        documentsDataGrid.getColumn(fieldname).setCaption(key.text)
                        documentsDataGrid.getColumn(fieldname).setRenderer(new WebDateRenderer(mongoConfig.getDateFormat()))
                        documentsDataGrid.getColumn(fieldname).setSortable(false)
                        break
                }

                fieldPicker.setOptionsMap(searchableFields)

            }

            documentsDl.load() //  fillGridWithData("", sortField)

            // Select the first row in the grid, but wait until the screen has actually loaded
            Iterator<KeyValueEntity> iterator = documentsDc.getItems().iterator()
            if (iterator.hasNext()) {
                documentsDataGrid.setSelected(iterator.next())
            }


        } catch (RuntimeException ex) {

            notifications.create().withDescription(ex.getMessage()).show()

        }


    }

    @Subscribe("documentsDataGrid")
    void onDocumentsDataGridSelection(DataGrid.SelectionEvent event) {

        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()

        try {
            if (keyValueEntity) {

                String tempFile = mongoService.getTempFilePathFromArchive(databaseParam.getValue(), keyValueEntity.getValue("ID").toString())

                File oFile = new File(tempFile)

                if (tempFile.toUpperCase().contains(".PDF")) {

                    // Modificeret da der var en fejl i CUBA standard
                    StreamResource resource = new MyStreamResource();

                    // Write to screen
                    resource.setStreamSupplier() {-> new FileInputStream(oFile)
                    }

                    resource.setFileName(oFile.getName())

                    image.setVisible(true)
                    downloadFile.setVisible(false)
                    image.setSource(resource)

                } else {

                    image.setVisible(false)
                    downloadFile.setVisible(true)

                }


            }

        } catch (Exception ex) {
            ex.printStackTrace()
            notifications.create().withCaption("Information").withDescription(ex.getMessage()).withType(Notifications.NotificationType.HUMANIZED).show()
        }


    }

    @Subscribe("documentsDataGrid.flowstatus")
    void onDocumentsDataGridFlowstatus(Action.ActionPerformedEvent event) {
        // Hvilket dokument står vi på
        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()
        if (keyValueEntity) {
            documentsBean.showWorkflowStatusOfDocument(this, databaseParam.getValue(), keyValueEntity)
        }

    }


    @Subscribe("documentsDataGrid.documentemail")
    void onDocumentsDataGridDocumentemail(Action.ActionPerformedEvent event) {

        // Hvilket dokument står vi på
        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()
        if (keyValueEntity) {
            documentsBean.sendDocumentWithEmail(this, databaseParam.getValue(), keyValueEntity)
        }

    }


    @Subscribe("documentsDataGrid.documentcomments")
    void onDocumentsDataGridDocumentcomments(Action.ActionPerformedEvent event) {


        // Hvilket dokument står vi på
        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()
        if (keyValueEntity) {
            CommentsScreen commentsScreen = screenBuilders.screen(this)

                    .withScreenClass(CommentsScreen.class)
                    .withLaunchMode(OpenMode.DIALOG)
                    .withAfterCloseListener {e -> documentsDl.load()
                    }
                    .build()

            commentsScreen.setDatabase(databaseParam.getValue())
            commentsScreen.setDocumentid(keyValueEntity.getValue("ID").toString())

            commentsScreen.show()


        }


    }

    @Subscribe("documentsDataGrid.fieldinfo")
    void onDocumentsDataGridFieldInfo(Action.ActionPerformedEvent event) {

        // Hvilket dokument står vi på
        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()
        if (keyValueEntity) {
            FieldinfoScreen fieldinfoScreen = screenBuilders.screen(this)
                    .withScreenClass(FieldinfoScreen.class)
                    .withLaunchMode(OpenMode.DIALOG)
                    .build()

            fieldinfoScreen.setDatabase(databaseParam.getValue())
            fieldinfoScreen.setDocumentid(keyValueEntity.getValue("ID").toString())
            fieldinfoScreen.show()
        }


    }

    @Subscribe("documentsDataGrid.deletedocument")
    void onDocumentsDataGridDeletedocument(Action.ActionPerformedEvent event) {
        // Hvilket dokument står vi på
        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()
        if (keyValueEntity) {

            // Display question if the document should be deleted
            dialogs.createOptionDialog()
                    .withCaption(messages.formatMessage(Documents.class, "deleteDocument"))
                    .withMessage(messages.formatMessage(Documents.class, "deleteDocumentQuestion"))
                    .withActions(new DialogAction(DialogAction.Type.YES)
                            .withHandler({e ->

                                // Delete the document
                                archiveService.MarkDeleteDocument(database, keyValueEntity.getValue("ID").toString())

                                // Display message that the document was deleted
                                notifications.create(Notifications.NotificationType.TRAY)
                                        .withCaption(messages.formatMessage(Documents.class, "documentDeleted"))
                                        .show()

                                // Reload the grid
                                documentsDl.load()

                            }),
                            new DialogAction(DialogAction.Type.NO))
                    .show()

            // documentsBean.deleteDocument(this, databaseParam.getValue(), keyValueEntity)
        }
    }

    @Subscribe("downloadFile")
    void onDownloadFileClick(Button.ClickEvent event) {

        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()

        try {

            if (keyValueEntity) {

                String tempFile = mongoService.getTempFilePathFromArchive(databaseParam.getValue(), keyValueEntity.getValue("ID").toString())

                File oFile = new File(tempFile)

                // Modificeret da der var en fejl i CUBA standard
                StreamResource resource = new MyStreamResource();

                // Write to screen
                resource.setStreamSupplier() {-> new FileInputStream(oFile)
                }

                resource.setFileName(oFile.getName())

                exportDisplay.show(new ByteArrayDataProvider(resource.getStreamSupplier().get().getBytes()), oFile.getName(), ExportFormat.getByExtension(FilenameUtils.getExtension(oFile.getName())))

            }

        } catch (FileStorageException ex) {
            notifications.create().withCaption("Information").withDescription(ex.getMessage()).withType(Notifications.NotificationType.HUMANIZED).show()
        }


    }


    @Install(to = "documentsDataGrid", subject = "rowsCountTotalCountDelegate")
    private Long documentsDataGridRowsCountTotalCountDelegate(DataLoadContext dataLoadContext) {
        return mongoService.getMongoDataCount(databaseParam.getValue(), filterObject)
    }

    @Install(to = "folderTypeFieldsDl", target = Target.DATA_LOADER)
    private List<FolderTypeFields> folderTypeFieldsDlLoadDelegate(LoadContext<FolderTypeFields> loadContext) {
        return null
    }


    @Install(to = "documentsDl", target = Target.DATA_LOADER)
    private List<KeyValueEntity> documentsDlLoadDelegate(ValueLoadContext valueLoadContext) {
        try {

            if (!databaseService.isDatabaseValid(tenantParam.getValue(), databaseParam.getValue())) {
                throw new RuntimeException(messages.formatMessage(getClass(), "databaseNotValid", tenantParam.getValue(), databaseParam.getValue()))
            }

            Foldertype folderType = mongoService.getFolderTypeFromKey(tenantParam.getValue(), databaseParam.getValue(), keyParam.getValue())

            List<KeyValueEntity> keyValueEntityList = []

            int pageSize = documentsDl.getMaxResults()
            //  int page = documentsDl.getFirstResult() / pageSize + 1;

            def mongoDocuments = mongoService.getMongoDataPage(tenantParam.getValue(), databaseParam.getValue(), filterObject, searchObject, documentsDl.getFirstResult(), pageSize, folderType.sort)

            // Find out which fields are double fields
            String configuredDoubleColumns = ""
            folderType.foldertypefields.each {FolderTypeFields folderTypeFields ->
                // Or FieldType.AMOUNT

                if (folderTypeFields.fieldtype == FieldType.DOUBLE || folderTypeFields.fieldtype == FieldType.AMOUNT) {
                    // Save each field name in a concatenated string
                    configuredDoubleColumns = configuredDoubleColumns + folderTypeFields.fieldname + ","
                }

            }

            mongoDocuments.each {MongoTempDocument doc ->

                KeyValueEntity entity = new KeyValueEntity()

                entity.setValue("ID", doc.id)
                entity.setValue("mimetype", doc.mimetype)
                entity.setValue("filename", doc.filename)

                if (doc.isComments) {
                    entity.setValue("icon", "COMMENTS_O")
                } else {
                    // Vigtigt at alle records får en værdi
                    entity.setValue("icon", "DIALOG_CLOSE")
                }

                boolean searchHit = false

                doc.mongoFields.each {field ->
                    // log.debug("Field ${field.name}: value: ${field.value}")
                    if (configuredDoubleColumns.contains(field.name)) {
                        // Get the type of field.value
                        if (field.type == "String") {
                            // Convert the string to double if it actually a string - hopefully it is not a string
                            field.value = field.getObjectValue().toString().replace(",", ".")
                            try {
                                entity.setValue(field.name, Double.parseDouble((String) field.getObjectValue()))
                            } catch (Exception e) {
                                log.warn("Could not convert field ${field.name} to double")
                            }

                        } else {
                            entity.setValue(field.name, (Double) field.getObjectValue())
                        }

                    } else {
                        entity.setValue(field.name, field.getObjectValue())
                    }


                }

                keyValueEntityList.add(entity)

            }

            image.reset()

            return keyValueEntityList
// return []

        } catch (Exception e) {
            handleExceptionWithNotification(e);
            // return new ArrayList<>();
        }
    }


    private void handleExceptionWithNotification(Exception e) {
        log.error(e.getMessage());
        notifications.create().withCaption(e.getMessage()).show();
    }

    @Subscribe("documentsDataGrid.refresh")
    void onDocumentsDataGridRefresh(Action.ActionPerformedEvent event) {
        documentsDl.load()
    }

    @Subscribe("documentsDataGrid.startonflow")
    void onDocumentsDataGridStartonflow(Action.ActionPerformedEvent event) {

        try {

            // Hvilket dokument står vi på
            KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()

            // Er der egentlig markeret et dokument
            if (keyValueEntity) {
                documentsBean.startOnWorkflow(this, databaseParam.getValue(), keyValueEntity)
            }

        } catch (RuntimeException ex) {

            // Der skete en fejl - Vis fejlmeldingen
            notifications.create(Notifications.NotificationType.WARNING).withCaption(ex.getMessage()).show()

        }


    }

}