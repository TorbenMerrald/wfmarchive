package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.camel.components.workflowmanager.utilities.ConnectionParameters
import dk.bpas.camel.components.workflowmanager.utilities.StartDocumentOnProcess
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.ConfigService
import dk.bpas.wfmarchive.service.DatabaseService
import groovy.util.logging.Slf4j
import org.flowable.common.engine.api.FlowableException
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

@Slf4j
public class StartDocumentOnWorkflow implements JavaDelegate {

    private Expression documentType
    private Expression documentId
    private Expression workflow
    private Expression taskDisplayName
    private Expression attachmentControlName

    @Override
    void execute(DelegateExecution execution) {

        ConfigService configServiceBean = AppBeans.get(ConfigService.class)
        DatabaseService databaseService = AppBeans.get(DatabaseService.class)

        def startDocumentOnProcess = new StartDocumentOnProcess()

        startDocumentOnProcess.connectionparameters = new ConnectionParameters(
                url: configServiceBean.wfmManagerConfig().hostName,
                port: configServiceBean.wfmManagerConfig().port,
                user: configServiceBean.wfmManagerConfig().userName,
                password: configServiceBean.wfmManagerConfig().password,
                domain: databaseService.getCurrentDatabase().name)

        if (documentType.getValue(execution).getClass().getSimpleName()=="DocumentType") {
            DocumentType documentTypeInstance = (DocumentType) documentType.getValue(execution)
            startDocumentOnProcess.documenttype = documentTypeInstance.name
        } else {
            startDocumentOnProcess.documenttype = (String) documentType.getValue(execution)
        }

        startDocumentOnProcess.documentid = (String) documentId.getValue(execution)
        startDocumentOnProcess.process = (String) workflow.getValue(execution)
        startDocumentOnProcess.taskdisplayname = (String) taskDisplayName.getValue(execution)
        startDocumentOnProcess.attachmentcontrolname = (String) attachmentControlName.getValue(execution)

        startDocumentOnProcess.exec()

        if (startDocumentOnProcess.requeststatus == 'true') {
            log.info("Successfully started the document on a process")
        } else {
            log.error(startDocumentOnProcess.errordescription)
            throw new FlowableException(startDocumentOnProcess.errordescription)
        }

    }
}

