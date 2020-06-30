package dk.bpas.wfmarchive.web.screens

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataLoadContext
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.Route
import com.haulmont.cuba.gui.components.BrowserFrame
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.components.GroupBoxLayout
import com.haulmont.cuba.gui.components.StreamResource
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.components.TextInputField
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.model.KeyValueCollectionLoader
import com.haulmont.cuba.gui.navigation.UrlParamsChangedEvent
import com.haulmont.cuba.gui.screen.Install
import com.haulmont.cuba.gui.screen.LoadDataBeforeShow
import com.haulmont.cuba.gui.screen.MessageBundle
import com.haulmont.cuba.gui.screen.Screen
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.Target
import com.haulmont.cuba.gui.screen.UiController
import com.haulmont.cuba.gui.screen.UiDescriptor
import com.haulmont.cuba.web.gui.components.renderers.WebNumberRenderer
import dk.bpas.wfmarchive.config.MongoConfig
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.FolderTypeFields
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.pojos.MongoTempDocument
import dk.bpas.wfmarchive.service.MongoService
import groovy.json.JsonSlurper
import org.slf4j.Logger

import javax.inject.Inject
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.stream.Collectors

@Route(path = "documents", root = true)
@UiController("wfmarchive_Documents")
@UiDescriptor("Documents.xml")
@LoadDataBeforeShow
class Documents extends Screen {

    String database
    String key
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

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        // If this screen is called through the folder display, then we are not able to get the parameters from the querystring
        if (database) {
            databaseParam.setValue(database)
            if (key) keyParam.setValue(key)
            if (caption) this.window.setCaption(caption)
            // fillGridWithData("", "")
            // documentsDl.load()
        }
    }


    @Subscribe("searchParam")
    void onSearchParamTextChange(TextInputField.TextChangeEvent event) {
        documentsDl.load()
      //  fillGridWithData(event.getText())
    }


    @Subscribe
    void onUrlParamsChanged(UrlParamsChangedEvent event) {

        try {

            log.info('onUrlParamsChanged')

            String jsonEncoded = event.getParams().get("json")

            if (jsonEncoded) {

                String jsonTextDecoded = new String(Base64.getUrlDecoder().decode(jsonEncoded))

                log.debug(jsonTextDecoded)

                JsonSlurper jsonSlurper = new JsonSlurper()

                def json = jsonSlurper.parseText(jsonTextDecoded)

                log.debug(json.dump())

                def database = json.database
                def key = json.key
                def filter = json.filter

                databaseParam.setValue(database.toString())
                keyParam.setValue(key.toString())
                filterParam.setValue(filter.toMapString())
                searchParam.setValue("")

                log.info("Database ${database} - Key ${key} - Filter - ${filterObject.toMapString()}")

                filterObject = filter

            } else {

                log.debug('******')
                log.debug(event.dump())

                def database = event.getParams().get("database")
                def key = event.getParams().get("key")

                log.debug("Database: ${database}, Key: ${key}")

                def filter = [:]
                event.getParams().each {param ->
                    if (!(param.key in ['database', 'key'])) {
                        filter.put(param.key.replace('_', '.'), param.value)
                    }
                }

                log.debug("Filter: ${filter.toMapString()}")

                databaseParam.setValue(database)
                keyParam.setValue(key)
                filterParam.setValue(filter.toMapString())
                searchParam.setValue("")

                filterObject = filter

                log.info("Database ${database} - Key ${key} - Filter - ${filterObject.toMapString()}")

            }


        } catch (RuntimeException ex) {

            notifications.create().withCaption("Error").withDescription(ex.getMessage()).show()

        }


    }


    @Subscribe
    void onAfterShow(AfterShowEvent event) {

        try {


            Foldertype folderType = mongoService.getFolderTypeFromKey(keyParam.getValue())

            String sortField = folderType.sortfield


            // Undersøg hvilke felter der skal vises på skærmen

            int fieldNo
            fieldNo = 0


            mongoService.getFieldsFromKey(keyParam.getValue()).each {FolderTypeFields key ->

                fieldNo = fieldNo + 1

                documentGroupBox.setCaption(folderType.description)

                // Id skal defineres udfra en keyParam i url, således at der kan være forskellige opsætninger
                documentsDataGrid.setId(keyParam.getValue())

                def fieldname = key.fieldname


                switch (key.fieldtype) {
                    case FieldType.TEXT:
                        documentsDc.addProperty(fieldname, String.class)
                        documentsDataGrid.addColumn(fieldname, documentsDc.getEntityMetaClass().getPropertyPath(fieldname));
                        documentsDataGrid.getColumn(fieldname).setCaption(key.text)
                        break
                    case FieldType.DOUBLE:
                        documentsDc.addProperty(fieldname, Double.class)
                        documentsDataGrid.addColumn(fieldname, documentsDc.getEntityMetaClass().getPropertyPath(fieldname));
                        documentsDataGrid.getColumn(fieldname).setCaption(key.text)

                        break
                    case FieldType.DATE:
                        documentsDc.addProperty(fieldname, Date.class)
                        documentsDataGrid.addColumn(fieldname, documentsDc.getEntityMetaClass().getPropertyPath(fieldname))
                        documentsDataGrid.getColumn(fieldname).setCaption(key.text)
                        //   ocumentsDataGrid.sort(fieldname, DataGrid.SortDirection.ASCENDING)
                        //   documentsDataGrid.getColumn(fieldname).setRenderer(new WebDateRenderer(mongoConfig.getDateFormat()))
                        break
                }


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

            // Write to screen
            StreamResource resource = image.createResource(StreamResource.class)
            resource.setStreamSupplier() {->
                new FileInputStream(oFile)
            }


            // resource.setMimeType(keyValueEntity.getValue("contentType").toString())
            // TODO Hent den korrekt mimetype fra dokumentet
            resource.setMimeType("application/pdf")


            image.setSource(resource)

        }


    }


    def fillGridWithData(String searchFor, String sortField) {

        try {


            documentsDc.items = null


            def mongoDocuments = mongoService.getMongoData(databaseParam.getValue(), filterObject)

            mongoDocuments.each {MongoTempDocument mongoTempDocument ->

                // create KeyValueEntity instances
                KeyValueEntity entity = new KeyValueEntity()

                entity.setValue("ID", mongoTempDocument.id)
                entity.setValue("mimetype", mongoTempDocument.mimetype)

                boolean searchHit = false

                mongoTempDocument.mongoFields.each {field ->

                    if (searchFor.trim() != "") {

                        // We need to filter
                        if (!searchHit) {

                            if (field.getValue().toString().toUpperCase().contains(searchFor.toUpperCase())) {
                                searchHit = true
                            }

                        }

                    } else {
                        searchHit = true
                    }


                    entity.setValue(field.name, field.value)
                }

                if (searchHit) {
                    documentsDc.getMutableItems().add(entity)
                }

            }


            if (!sortField.isEmpty()) {
                documentsDataGrid.sort(sortField, DataGrid.SortDirection.DESCENDING)
            }


            // Load first displayed record in grid
            if (documentsDc.items.size() > 0) {
                documentsDataGrid.setSelected(documentsDc.getItems().first())
            } else {
                notifications.create().withDescription(messageBundle.getMessage("nodocuments")).show()
            }


        } catch (RuntimeException ex) {

            notifications.create().withDescription(ex.getMessage()).show()

        }


    }

    @Install(to = "documentsDataGrid", subject = "rowsCountTotalCountDelegate")
    private Long documentsDataGridRowsCountTotalCountDelegate(DataLoadContext dataLoadContext) {
        return 0L
    }

    @Install(to = "documentsDl", target = Target.DATA_LOADER)
    private List<KeyValueEntity> documentsDlLoadDelegate(ValueLoadContext valueLoadContext) {
        try {

            List<KeyValueEntity> keyValueEntityList = []

            int pageSize = documentsDl.getMaxResults()
          //  int page = documentsDl.getFirstResult() / pageSize + 1;

            def mongoDocuments = mongoService.getMongoDataPage(databaseParam.getValue(), filterObject, documentsDl.getFirstResult(), pageSize)

            mongoDocuments.each { doc->

                KeyValueEntity entity = new KeyValueEntity()

                entity.setValue("ID", doc.id)
                entity.setValue("mimetype", doc.mimetype)

                boolean searchHit = false

                doc.mongoFields.each {field ->
                    entity.setValue(field.name, field.value)
                }

                keyValueEntityList.add(entity)

            }

            return keyValueEntityList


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


}