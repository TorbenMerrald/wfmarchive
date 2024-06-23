package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.components.workflowmanager.ConnectionParameters
import dk.bpas.components.workflowmanager.SimpleOkHttpCookieJar
import dk.bpas.components.workflowmanager.StartDocumentOnProcess
import dk.bpas.wfmarchive.config.WorkflowManagerConfig
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.WorkflowStatusService
import groovy.util.logging.Slf4j
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.flowable.common.engine.api.FlowableException
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

import java.util.concurrent.TimeUnit

@Slf4j
public class StartDocumentOnWorkflow implements JavaDelegate {

    private Expression archive
    private Expression documentType
    private Expression documentId
    private Expression workflow
    private Expression taskDisplayName
    private Expression attachmentControlName

    @Override
    void execute(DelegateExecution execution) {
        try {
            WorkflowStatusService workflowStatusService = AppBeans.get(WorkflowStatusService.class)
            WorkflowManagerConfig workflowManagerConfig = workflowStatusService.getWorkflowManagerConfig()

            OkHttpClient okHttpClient = createOkHttpClient(workflowManagerConfig)

            String archiveStr = archive.getValue(execution) as String
            ConnectionParameters conn = workflowStatusService.LoginToWorkflowManager(okHttpClient, archiveStr)

            def startOnProcess = new StartDocumentOnProcess(
                    client: okHttpClient,
                    connectionparameters: conn,
                    process: workflow.getValue(execution) as String,
                    documentid: documentId.getValue(execution) as String,
                    attachmentcontrolname: attachmentControlName.getValue(execution) as String,
                    taskdisplayname: taskDisplayName.getValue(execution) as String
            )

            if (documentType.getValue(execution) instanceof DocumentType) {
                startOnProcess.documenttype = (documentType.getValue(execution) as DocumentType).name
            } else {
                startOnProcess.documenttype = documentType.getValue(execution) as String
            }

            startOnProcess.exec()
            if (startOnProcess.requeststatus == 'true') {
                log.info("Successfully started the document on a process")
            } else {
                log.error("Failed to start document: ${startOnProcess.errordescription}")
                throw new FlowableException(startOnProcess.errordescription)
            }
        } catch (FlowableException e) {
            log.error("Flowable exception while starting document on workflow: ${e.message}", e)
            throw e
        } catch (Exception e) {
            log.error("Unexpected error while starting document on workflow: ${e.message}", e)
            throw new FlowableException("Unexpected error while starting document on workflow", e)
        }
    }

    private OkHttpClient createOkHttpClient(WorkflowManagerConfig workflowManagerConfig) {
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor()
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY)

        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .cookieJar(new SimpleOkHttpCookieJar())
                .callTimeout(workflowManagerConfig.getCallTimeoutSeconds(), TimeUnit.SECONDS)
                .connectTimeout(workflowManagerConfig.getConnectTimeoutSeconds(), TimeUnit.SECONDS)

        if (workflowManagerConfig.getOkHttpLogging()) {
            builder.addInterceptor(loggingInterceptor)
        }

        return builder.build()
    }
}