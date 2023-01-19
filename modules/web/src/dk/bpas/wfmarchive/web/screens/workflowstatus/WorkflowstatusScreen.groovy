package dk.bpas.wfmarchive.web.screens.workflowstatus

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.MessageTools
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.model.KeyValueCollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.service.MongoService
import dk.bpas.wfmarchive.service.WorkflowStatusService
import org.bson.Document

import javax.inject.Inject
import java.text.SimpleDateFormat

@UiController("wfmarchive_WorkflowstatusScreen")
@UiDescriptor("workflowstatus-screen.xml")
class WorkflowstatusScreen extends Screen {


    String database
    String documentid

    @Inject
    KeyValueCollectionContainer fieldValuesDc

    @Inject
    KeyValueCollectionLoader fieldValuesDl

    @Inject
    MongoService mongoService
    @Inject
    DataGrid fieldsDataGrid
    @Inject
    MessageTools messageTools
    @Inject
    Messages messages
    @Inject
    WorkflowStatusService workflowStatusService


    @Install(to = "fieldValuesDl", target = Target.DATA_LOADER)
    private List<KeyValueEntity> fieldValuesDlLoadDelegate(ValueLoadContext valueLoadContext) {

        List<KeyValueEntity> keyValueEntityList = []

        // Get this 1 document
        Document doc = mongoService.getMongoDataOne(database, documentid)

        if (!doc) {
            throw new RuntimeException("The documentid was not found in the database")
        }

        // Only interested in the metadata
        Document metaData = doc.get("metadata")
        String barcode = metaData.getString("barcode")

        workflowStatusService.getWorkflowStatus(database, barcode)

        metaData.keySet().each {key ->

            // Objektets type
            def o = metaData.get(key)

            KeyValueEntity entity = new KeyValueEntity()

            entity.setValue("Name", key)
            entity.setValue("Datatype", o.getClass().getSimpleName())

            switch (o.getClass().getSimpleName()) {
                case "String":
                    entity.setValue("Value", metaData.getString(key).toString())
                    break
                case "Double":
                    entity.setValue("Value", metaData.getDouble(key).toString())
                    break
                case "Date":
                    entity.setValue("Value", new SimpleDateFormat("yyyyMMdd").format(metaData.getDate(key)).toString())
                    break
                default:
                    entity.setValue("Value", metaData.get(key).toString())
                    break
            }

            keyValueEntityList.add(entity)

        }


        return keyValueEntityList.sort {
            it.getValue("Name")
        }
    }

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        fieldValuesDc.addProperty("Name", String.class)
        fieldsDataGrid.addColumn(messages.getMessage(getClass(), "fieldName"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Name"))

        fieldValuesDc.addProperty("Value", String.class)
        fieldsDataGrid.addColumn(messages.getMessage(getClass(), "fieldValue"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Value"))

        fieldValuesDc.addProperty("Datatype", String.class)
        fieldsDataGrid.addColumn(messages.getMessage(getClass(), "fieldDatatype"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Datatype"))

        fieldValuesDl.load()

    }

    @Subscribe
    void onInit(InitEvent event) {

    }

}