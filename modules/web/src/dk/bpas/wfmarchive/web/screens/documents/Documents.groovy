package dk.bpas.wfmarchive.web.screens.documents

import com.haulmont.addon.bproc.web.services.TenantUiHelper
import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.cuba.core.app.EmailService
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.*
import com.haulmont.cuba.gui.*
import com.haulmont.cuba.gui.app.core.inputdialog.DialogActions
import com.haulmont.cuba.gui.app.core.inputdialog.DialogOutcome
import com.haulmont.cuba.gui.app.core.inputdialog.InputParameter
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
import com.haulmont.cuba.web.gui.components.renderers.WebHtmlRenderer
import com.mchange.io.FileUtils
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.config.MongoConfig
import dk.bpas.wfmarchive.entity.*
import dk.bpas.wfmarchive.pojo.MyStreamResource
import dk.bpas.wfmarchive.pojos.MongoTempDocument
import dk.bpas.wfmarchive.service.ArchiveService
import dk.bpas.wfmarchive.service.CustomControllerService
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.MongoService
import dk.bpas.wfmarchive.service.WorkflowStatusService
import dk.bpas.wfmarchive.web.screens.comments.CommentsScreen
import dk.bpas.wfmarchive.web.screens.fieldinfo.FieldinfoScreen
import dk.bpas.wfmarchive.web.screens.workflowstatus.WorkflowstatusScreen
import groovy.json.JsonSlurper
import org.apache.commons.io.FilenameUtils
import org.bson.Document
import org.slf4j.Logger

import javax.inject.Inject
import javax.inject.Named
import java.text.DecimalFormat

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
     * Saves screen settings.
     */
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
            if (caption) this.window.setCaption(caption)
            // fillGridWithData("", "")
            // documentsDl.load()
        }
/*

        if (security.isSpecificPermitted("document.isStartDocumentOnWorkflow")) {
            documentsDataGridStartonflow.setVisible(true)
        } else {
            documentsDataGridStartonflow.setVisible(false)
        }
*/


        // Feltet skal først vises hvis et søgefelt vælges
        searchParam.setVisible(false)

        // Id skal defineres udfra en keyParam i url, således at der kan være forskellige opsætninger
        String currentId = documentsDataGrid.getId()
        documentsDataGrid.setId(currentId + "-" + keyParam.getValue())


    }


    @Subscribe(id = "documentsDl", target = Target.DATA_LOADER)
    void onDocumentsDlPostLoad(KeyValueCollectionLoader.PostLoadEvent event) {
        try {
            documentsDataGrid.setSelected(event.getLoadedEntities().first())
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

                log.debug('******')
                log.debug(event.dump())

                tenant = event.getParams().get("tenant")

                def database = event.getParams().get("database")
                if (!database) {
                    database = event.getParams().get("archive")
                }
                def view = event.getParams().get("view")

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


            //   String tenantId = tenantProvider.currentUserTenantId
            //   if (tenantId.equalsIgnoreCase('no_tenant')) {
            //       tenantId = tenant
            //   }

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
                        documentsDataGrid.getColumn(fieldname).setRenderer(new WebHtmlRenderer(""))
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


        } catch (RuntimeException ex) {

            notifications.create().withDescription(ex.getMessage()).show()

        }


    }

    @Subscribe("documentsDataGrid")
    void onDocumentsDataGridSelection(DataGrid.SelectionEvent event) {

        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()


        if (keyValueEntity) {

            String tempFile = mongoService.getTempFilePathFromMongo(databaseParam.getValue(), keyValueEntity.getValue("ID").toString())

            File oFile = new File(tempFile)


            if (tempFile.toUpperCase().contains(".PDF")) {

                // Modificeret da der var en fejl i CUBA standard
                StreamResource resource = new MyStreamResource();

                // Write to screen
                resource.setStreamSupplier() {->
                    new FileInputStream(oFile)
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


    }

    @Subscribe("documentsDataGrid.flowstatus")
    void onDocumentsDataGridFlowstatus(Action.ActionPerformedEvent event) {
        // Hvilket dokument står vi på
        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()
        if (keyValueEntity) {

            // Get this 1 document
            Document doc = mongoService.getMongoDataOne(databaseParam.getValue(), keyValueEntity.getValue("ID").toString())

            if (!doc) {
                throw new RuntimeException("The documentid was not found in the database")
            }

            // Only interested in the metadata
            Document metaData = doc.get("metadata")
            String barcode = metaData.getString("barcode")

            if (barcode) {

                def status = workflowStatusService.getWorkflowStatus(database, barcode)
                // def status = workflowStatusService.getWorkflowStatus("TS2", barcode)

                WorkflowstatusScreen workflowstatusScreen = screenBuilders.screen(this)

                        .withScreenClass(WorkflowstatusScreen.class)
                        .withLaunchMode(OpenMode.DIALOG)
                        .build()

                workflowstatusScreen.setMessage(status.message)
                workflowstatusScreen.setWfStatus(status.wfStatus)
                workflowstatusScreen.setWfTaskName(status.wfTaskName)
                workflowstatusScreen.setEditorsResolved(status.editorsResolved.toString())
                workflowstatusScreen.show()


            } else {
                WorkflowstatusScreen workflowstatusScreen = screenBuilders.screen(this)

                        .withScreenClass(WorkflowstatusScreen.class)
                        .withLaunchMode(OpenMode.DIALOG)
                        .build()

                workflowstatusScreen.setMessage(messages.formatMessage(getClass(), "noBarcodeFoundOnDocument"))
                workflowstatusScreen.show()

            }

        }

    }


    @Subscribe("documentsDataGrid.documentemail")
    void onDocumentsDataGridDocumentemail(Action.ActionPerformedEvent event) {

        // Hvilket dokument står vi på
        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()
        if (keyValueEntity) {

            def database = databaseParam.getValue()
            def documentId = keyValueEntity.getValue("ID").toString()


            dialogs.createInputDialog(this)
                    .withCaption(messages.formatMessage(getClass(), "sendDocumentCaption"))
                    .withParameters(

                            InputParameter.parameter("to").withCaption(messages.formatMessage(getClass(), "sendDocumentTo")).withRequired(true),
                            InputParameter.stringParameter("cc").withCaption(messages.formatMessage(getClass(), "sendDocumentCc")),
                            InputParameter.stringParameter("bcc").withCaption(messages.formatMessage(getClass(), "sendDocumentBcc")),
                            InputParameter.stringParameter("subject").withCaption(messages.formatMessage(getClass(), "sendDocumentSubject")).withRequired(true),
                            InputParameter.stringParameter("body").withCaption(messages.formatMessage(getClass(), "sendDocumentBody")).withField {
                                TextArea field = uiComponents.create(TextArea.NAME)
                                field.setRows(5)
                                field.setCaption(messages.formatMessage(getClass(), "sendDocumentBody"))
                                field.setWidthFull()
                                return field
                            }
                    )
                    .withValidator {context ->
                        def to = context.getValue("to").toString()

                        def emailRegex = ~/^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,6}$/
                        // def emailRegex = ~/.+@.+\\..+/

                        def isValidEmail = emailRegex.matcher(to).matches()
                        if (!isValidEmail) {
                            return ValidationErrors.of(messages.formatMessage(getClass(), "sendDocumentEmailInvalid"))
                        } else {
                            return ValidationErrors.none()
                        }

                    }
                    .withActions(DialogActions.OK_CANCEL)

                    .withCloseListener({closeEvent ->
                        if (closeEvent.closedWith(DialogOutcome.OK)) {

                            String tempFile = mongoService.getTempFilePathFromMongo(database, documentId)
                            File oFile = new File(tempFile)
                            EmailAttachment emailAttachment = new EmailAttachment(FileUtils.getBytes(oFile), oFile.name)

                            String body = closeEvent.getValue("body").toString()
                            if (body.isEmpty()) {
                                body = ""
                            }

                            EmailInfo emailInfo = EmailInfoBuilder.create()
                                    .setAddresses(closeEvent.getValue("to")?.toString())
                                    .setFrom(null)
                                    .addAttachment(emailAttachment)
                                    .setCc(closeEvent.getValue("cc")?.toString())
                                    .setBcc(closeEvent.getValue("bcc")?.toString())
                                    .setCaption(closeEvent.getValue("subject")?.toString())
                                    .setBody(body)
                                    .setSendInOneMessage(true)
                                    .build()

                            emailService.sendEmailAsync(emailInfo)

                            notifications.create()
                                    .withCaption(messages.formatMessage(getClass(), "sendDocumentEmailWasSend"))
                                    .show();
                        }
                    })

                    .show();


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
                    .withAfterCloseListener {e ->
                        documentsDl.load()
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

    @Subscribe("downloadFile")
    void onDownloadFileClick(Button.ClickEvent event) {

        KeyValueEntity keyValueEntity = (KeyValueEntity) documentsDataGrid.getSingleSelected()

        if (keyValueEntity) {

            String tempFile = mongoService.getTempFilePathFromMongo(databaseParam.getValue(), keyValueEntity.getValue("ID").toString())

            File oFile = new File(tempFile)

            // Modificeret da der var en fejl i CUBA standard
            StreamResource resource = new MyStreamResource();

            // Write to screen
            resource.setStreamSupplier() {->
                new FileInputStream(oFile)
            }

            resource.setFileName(oFile.getName())

            exportDisplay.show(new ByteArrayDataProvider(resource.getStreamSupplier().get().getBytes()), oFile.getName(), ExportFormat.getByExtension(FilenameUtils.getExtension(oFile.getName())))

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

            log.info("*** Loading data from Mongo ***")

            Foldertype folderType = mongoService.getFolderTypeFromKey(tenantParam.getValue(), databaseParam.getValue(), keyParam.getValue())

            List<KeyValueEntity> keyValueEntityList = []

            int pageSize = documentsDl.getMaxResults()
            //  int page = documentsDl.getFirstResult() / pageSize + 1;

            def mongoDocuments = mongoService.getMongoDataPage(databaseParam.getValue(), filterObject, searchObject, documentsDl.getFirstResult(), pageSize, folderType.sort)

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
                    log.debug("Field ${field.name}: value: ${field.value}")
                    entity.setValue(field.name, field.value)
                }

                keyValueEntityList.add(entity)

            }

            return keyValueEntityList
// return []

        } catch (Exception e) {
            handleExceptionWithNotification(e);
            // return new ArrayList<>();
        }
    }


    private void handleExceptionWithNotification(Exception e) {
        log.error(e.getMessage());
        notifications.create(Notifications.NotificationType.ERROR)
                .withPosition(Notifications.Position.BOTTOM_RIGHT)
                .withCaption(e.getMessage())
                .show();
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


                dialogs.createInputDialog(this)
                        .withCaption(messages.formatMessage(getClass(), "chooseworkflowcaption"))
                        .withParameters(

                                InputParameter.parameter("workflow")
                                        .withField {
                                            LookupField<Workflows> field = uiComponents.create(LookupField.of(Workflows.class))
                                            field.setRequired(true)
                                            field.setOptionsList(dataManager.load(Workflows.class)
                                                    .query("e.database.name = :database")
                                                    .parameter("database", database)
                                                    .list())
                                            field.setCaption(messages.formatMessage(getClass(), "workflowfieldcaption"))
                                            field.setWidthFull()
                                            return field;
                                        }
                        )
                        .withActions(DialogActions.OK_CANCEL)
                        .withCloseListener {closeEvent ->
                            if (closeEvent.closedWith(DialogOutcome.OK)) {

                                // Hvilket flow blev valgt
                                Workflows workflows = (Workflows) closeEvent.getValue("workflow");

                                def caption = messages.formatMessage(getClass(), "docstartedonflow", workflows.name)

                                Database thisDatabase = databaseService.getDatabase(database)

                                // Start dette dokument på O flow via preprocess "startonflow"
                                archiveService.StartDocumentOnPostProcess(database,
                                        keyValueEntity.getValue("ID").toString(), thisDatabase.iseriesPreprocess(), workflows.name)
                                notifications.create(Notifications.NotificationType.TRAY).withCaption(caption).show()

                            }
                        }
                        .show();

            }

        } catch (RuntimeException ex) {

            // Der skete en fejl - Vis fejlmeldingen
            notifications.create(Notifications.NotificationType.WARNING).withCaption(ex.getMessage()).show()

        }


    }

/*    @Subscribe("documentsDataGridFieldinfoBtn")
    void onDocumentsDataGridFieldinfoBtnClick(Button.ClickEvent event) {
        try {

            // Hvilket dokument står vi på
            def keyValueEntity = documentsDataGrid.getSingleSelected()

            // Er der egentlig markeret et dokument
            if (keyValueEntity) {

                def props = keyValueEntity.metaPropertyValues

                Dialogs.InputDialogBuilder builder = dialogs.createInputDialog(this)
                        .withCaption(messages.formatMessage(getClass(), "chooseworkflowcaption"))
                        .withActions(DialogActions.OK_CANCEL)

                props.each { prop ->

                    builder.build().parameters.add(InputParameter.stringParameter(prop.key).withCaption(prop.key).withDefaultValue(prop.value.toString()))


                }

                builder.show()

            }

        } catch (RuntimeException ex) {

            // Der skete en fejl - Vis fejlmeldingen
            notifications.create(Notifications.NotificationType.WARNING).withCaption(ex.getMessage()).show()

        }
    }*/
}