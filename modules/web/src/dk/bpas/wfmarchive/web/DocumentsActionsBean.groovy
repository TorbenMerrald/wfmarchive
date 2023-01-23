package dk.bpas.wfmarchive.web

import com.haulmont.cuba.core.app.EmailService
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.core.global.Security
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.screen.FrameOwner
import com.haulmont.cuba.gui.screen.OpenMode
import dk.bpas.wfmarchive.service.ArchiveService
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.MongoService
import dk.bpas.wfmarchive.service.WorkflowStatusService
import dk.bpas.wfmarchive.web.screens.documents.Documents
import dk.bpas.wfmarchive.web.screens.senddoccument.SenddocumentScreen
import dk.bpas.wfmarchive.web.screens.workflowstatus.WorkflowstatusScreen
import org.bson.Document
import org.springframework.stereotype.Component

import javax.inject.Inject

@Component(DocumentsActionsBean.NAME)

public class DocumentsActionsBean {

    public static final String NAME = "wfmarchive_DocumentsActionsBean";

    @Inject
    MongoService mongoService
    @Inject
    WorkflowStatusService workflowStatusService
    @Inject
    ScreenBuilders screenBuilders
    @Inject
    Messages messages


    @Inject
    DataManager dataManager
    @Inject
    Security security
    @Inject
    DatabaseService databaseService
    @Inject
    ArchiveService archiveService

    @Inject
    EmailService emailService

    def showWorkflowStatusOfDocument(FrameOwner frame, String database, KeyValueEntity keyValueEntity) {


        Document doc = mongoService.getMongoDataOne(database, keyValueEntity.getValue("ID").toString())

        if (!doc) {
            throw new RuntimeException("The documentid was not found in the database")
        }

        // Only interested in the metadata
        Document metaData = doc.get("metadata")
        String barcode = metaData.getString("barcode")

        barcode = "SS"

        if (barcode) {

            def status = workflowStatusService.getWorkflowStatus(database, barcode)
            // def status = workflowStatusService.getWorkflowStatus("TS2", "3001002000000001281937")

            WorkflowstatusScreen workflowstatusScreen = screenBuilders.screen(frame)

                    .withScreenClass(WorkflowstatusScreen.class)
                    .withLaunchMode(OpenMode.DIALOG)
                    .build()

            workflowstatusScreen.setMessage(status.message)
            workflowstatusScreen.setWfStatus(status.wfStatus)
            workflowstatusScreen.setWfTaskName(status.wfTaskName)
            workflowstatusScreen.setEditorsResolved(status.editorsResolved.toString())
            workflowstatusScreen.show()


        } else {
            WorkflowstatusScreen workflowstatusScreen = screenBuilders.screen(frame)

                    .withScreenClass(WorkflowstatusScreen.class)
                    .withLaunchMode(OpenMode.DIALOG)
                    .build()

            workflowstatusScreen.setMessage(messages.formatMessage(Documents.class, "noBarcodeFoundOnDocument"))
            workflowstatusScreen.show()

        }
    }

    def startOnWorkflow(FrameOwner frame, String database, KeyValueEntity keyValueEntity) {

/*

        dialogs.createInputDialog(frame)
                .withCaption(messages.formatMessage(Documents.class, "chooseworkflowcaption"))
                .withParameters(

                        InputParameter.parameter("workflow")
                                .withField {
                                    LookupField<Workflows> field = uiComponents.create(LookupField.of(Workflows.class))
                                    field.setRequired(true)
                                    field.setOptionsList(dataManager.load(Workflows.class)
                                            .query("e.database.name = :database")
                                            .parameter("database", database)
                                            .list())
                                    field.setCaption(messages.formatMessage(Documents.class, "workflowfieldcaption"))
                                    field.setWidthFull()
                                    return field;
                                }
                )
                .withActions(DialogActions.OK_CANCEL)
                .withCloseListener {closeEvent ->
                    if (closeEvent.closedWith(DialogOutcome.OK)) {

                        // Hvilket flow blev valgt
                        Workflows workflows = (Workflows) closeEvent.getValue("workflow");

                        def caption = messages.formatMessage(Documents.class, "docstartedonflow", workflows.name)

                        Database thisDatabase = databaseService.getDatabase(database)

                        // Start dette dokument på O flow via preprocess "startonflow"
                        archiveService.StartDocumentOnPostProcess(database,
                                keyValueEntity.getValue("ID").toString(), thisDatabase.iseriesPreprocess(), workflows.name)
                        notifications.create(Notifications.NotificationType.TRAY).withCaption(caption).show()

                    }
                }
                .show();
*/

    }

    def sendDocumentWithEmail(FrameOwner frame, String database, KeyValueEntity keyValue) {

        SenddocumentScreen senddocumentScreen = screenBuilders.screen(frame)

                .withScreenClass(SenddocumentScreen.class)
                .withLaunchMode(OpenMode.DIALOG)
                .build()

        senddocumentScreen.setDatabase(database)
        senddocumentScreen.setDocumentId(keyValue.getValue("ID").toString())
        senddocumentScreen.show()

    }

}