package dk.bpas.wfmarchive.web.screens.workflowstatus

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.MessageTools
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.model.KeyValueCollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.service.MongoService
import dk.bpas.wfmarchive.service.WorkflowStatusService
import groovy.util.logging.Slf4j
import org.bson.Document

import javax.inject.Inject

@Slf4j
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
    @Inject
    Screens screens
    @Inject
    Notifications notifications


    @Install(to = "fieldValuesDl", target = Target.DATA_LOADER)
    private List<KeyValueEntity> fieldValuesDlLoadDelegate(ValueLoadContext valueLoadContext) {


    }

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {


        // Get this 1 document
        Document doc = mongoService.getMongoDataOne(database, documentid)

        if (!doc) {
            throw new RuntimeException("The documentid was not found in the database")
        }

        // Only interested in the metadata
        Document metaData = doc.get("metadata")
        String barcode = metaData.getString("barcode")

        if (barcode) {
            def status = workflowStatusService.getWorkflowStatus(database, barcode)
            notifications.create(Notifications.NotificationType.HUMANIZED)
                    .withCaption("Workflow status for barcode: " + barcode)
                    .withDescription(status.toString())
                    .show()
        } else {
            log.info("No barcode found in the metadata")
        }


        fieldValuesDc.addProperty("Name", String.class)
        fieldsDataGrid.addColumn(messages.getMessage(getClass(), "fieldName"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Name"))

        fieldValuesDc.addProperty("Value", String.class)
        fieldsDataGrid.addColumn(messages.getMessage(getClass(), "fieldValue"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Value"))

        fieldValuesDc.addProperty("Datatype", String.class)
        fieldsDataGrid.addColumn(messages.getMessage(getClass(), "fieldDatatype"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Datatype"))

        fieldValuesDl.load()

    }


}