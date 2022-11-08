package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.components.workflowmanager.CommonLogin
import dk.bpas.components.workflowmanager.ConnectionParameters
import dk.bpas.components.workflowmanager.SimpleOkHttpCookieJar
import dk.bpas.components.workflowmanager.StartDocumentOnProcess
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.ConfigService
import dk.bpas.wfmarchive.service.DatabaseService
import groovy.util.logging.Slf4j
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.flowable.common.engine.api.FlowableException
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

@Slf4j
public class StartDocumentOnWorkflow implements JavaDelegate {

    private Expression archive
    private Expression documentType
    private Expression documentId
    private Expression workflow
    private Expression taskDisplayName
    private Expression attachmentControlName


    static OkHttpClient okHttpClient

    @Override
    void execute(DelegateExecution execution) {

        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor()

        // Vi logger alt, for bedre at kunne fejlfinde
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY)

        okHttpClient = new OkHttpClient.Builder()
                .cookieJar(new SimpleOkHttpCookieJar())
        // Sikrer at al HTTP kommunikation bliver logget - se https://github.com/square/okhttp/tree/master/okhttp-logging-interceptor
                .addInterceptor(loggingInterceptor)
                .build()

        ConfigService configServiceBean = AppBeans.get(ConfigService.class)
        DatabaseService databaseService = AppBeans.get(DatabaseService.class)

        def conn = new ConnectionParameters()
        conn.client = okHttpClient
        conn.url = configServiceBean.wfmManagerConfig().hostName
        conn.port = configServiceBean.wfmManagerConfig().port
        conn.user = configServiceBean.wfmManagerConfig().userName
        conn.password = configServiceBean.wfmManagerConfig().password
        conn.domain = (String) archive.getValue(execution)

        log.info("hostname: ${conn.url}")
        log.info("port: ${conn.port}")
        log.info("user: ${conn.user}")
        log.info("password: ${conn.password}")
        log.info("domain: ${conn.domain}")

        // Fyr denne af - hermed valideres parametre
        conn.exec()

        def login = new CommonLogin()
        // Vigtig for at bruge samme session
        login.setConnectionparameters(conn)
        login.client = okHttpClient

        // Log nu ind med parametre
        login.exec()


        def startOnProcess = new StartDocumentOnProcess()
        startOnProcess.client = okHttpClient
        startOnProcess.connectionparameters = conn
        startOnProcess.process = (String) workflow.getValue(execution)
        startOnProcess.documentid = (String) documentId.getValue(execution)
        startOnProcess.attachmentcontrolname = (String) attachmentControlName.getValue(execution)
        startOnProcess.taskdisplayname = (String) taskDisplayName.getValue(execution)
        if (documentType.getValue(execution).getClass().getSimpleName() == "DocumentType") {
            DocumentType documentTypeInstance = (DocumentType) documentType.getValue(execution)
            startOnProcess.documenttype = documentTypeInstance.name
        } else {
            startOnProcess.documenttype = (String) documentType.getValue(execution)
        }

        startOnProcess.exec()

        if (startOnProcess.requeststatus == 'true') {
            log.info("Successfully started the document on a process")
        } else {
            log.error(startOnProcess.errordescription)
            throw new FlowableException(startOnProcess.errordescription)
        }

    }
}

