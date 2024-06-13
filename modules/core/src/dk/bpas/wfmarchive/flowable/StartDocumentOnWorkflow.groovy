package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.components.workflowmanager.ConnectionParameters
import dk.bpas.components.workflowmanager.SimpleOkHttpCookieJar
import dk.bpas.components.workflowmanager.StartDocumentOnProcess
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.WorkflowStatusService
import groovy.util.logging.Slf4j
import okhttp3.OkHttpClient
import org.flowable.common.engine.api.FlowableException
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

@Slf4j
public class StartDocumentOnWorkflow implements JavaDelegate {

    // Expressions injected from Flowable context
    private Expression archive
    private Expression documentType
    private Expression documentId
    private Expression workflow
    private Expression taskDisplayName
    private Expression attachmentControlName

    private OkHttpClient okHttpClient
    private WorkflowStatusService workflowStatusService

    // Constructor for initializing dependencies
    StartDocumentOnWorkflow() {
        // Retrieve WorkflowStatusService from the application context
        this.workflowStatusService = AppBeans.get(WorkflowStatusService.class)
        // Initialize the OkHttpClient instance
        this.okHttpClient = createOkHttpClient()
    }

    @Override
    void execute(DelegateExecution execution) {
        // Extract the archive value from the execution context
        String archiveValue = (String) archive.getValue(execution)
        // Login to the workflow manager and obtain connection parameters
        ConnectionParameters conn = workflowStatusService.LoginToWorkflowManager(okHttpClient, archiveValue)

        // Check if the process needs to be retried due to a previous failure
        if (isRetryNeeded(execution)) {
            // Get the workflow status for the given archive and barcode
            def wfstatus = workflowStatusService.getWorkflowStatus(archiveValue, execution.getVariable("barcode").toString())
            if (!wfstatus) {
                // Start the document on the process if the status is not available
                startDocumentOnProcess(execution, conn)
            }
        } else {
            // Start the document on the process if no retry is needed - This is actually the first time
            startDocumentOnProcess(execution, conn)
        }
    }

    // Create and configure OkHttpClient instance
    private static OkHttpClient createOkHttpClient() {
        return new OkHttpClient.Builder()
                .cookieJar(new SimpleOkHttpCookieJar())
                .build()
    }

    // Determine if the process needs to be retried based on the execution context
    private static boolean isRetryNeeded(DelegateExecution execution) {
        return execution.getVariable("startOnProcessStatus").toString() == "failure"
    }

    // Start the document on the workflow process
    private void startDocumentOnProcess(DelegateExecution execution, ConnectionParameters conn) {
        def startOnProcess = new StartDocumentOnProcess(
                client: okHttpClient,
                connectionparameters: conn,
                process: (String) workflow.getValue(execution),
                documentid: (String) documentId.getValue(execution),
                attachmentcontrolname: (String) attachmentControlName.getValue(execution),
                taskdisplayname: (String) taskDisplayName.getValue(execution),
                documenttype: getDocumentType(execution)
        )

        try {
            // Execute the start process command
            startOnProcess.exec()
            if (startOnProcess.requeststatus == 'true') {
                log.info("Successfully started the document on a process")
                // Store a success status in the process instance context
                execution.setVariable("startOnProcessStatus", "success")
            } else {
                // Handle failure by logging and storing the error description
                handleFailure(execution, startOnProcess.errordescription)
            }
        } catch (Exception e) {
            // Handle exceptions by logging and storing the error description
            handleFailure(execution, e.message)
        }
    }

    // Get the document type from the execution context, handling different types
    private String getDocumentType(DelegateExecution execution) {
        def docTypeValue = documentType.getValue(execution)
        return docTypeValue instanceof DocumentType ? docTypeValue.name : (String) docTypeValue
    }

    // Handle failures by logging and storing error details in the execution context
    private void handleFailure(DelegateExecution execution, String errorDescription) {
        log.error("Error starting document on process: ${errorDescription}")
        execution.setVariable("startOnProcessStatus", "failure")
        execution.setVariable("errorDescription", errorDescription)
        throw new FlowableException("An error occurred while starting the document on a process: ${errorDescription}")
    }
}