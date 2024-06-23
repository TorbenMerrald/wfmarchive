package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.AppBeans
import dk.bpas.components.workflowmanager.CommonLogin
import dk.bpas.components.workflowmanager.ConnectionParameters
import dk.bpas.components.workflowmanager.SimpleOkHttpCookieJar
import dk.bpas.components.workflowmanager.WorkflowStatus
import dk.bpas.wfmarchive.config.WorkflowManagerConfig
import groovy.util.logging.Slf4j
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
@Service(WorkflowStatusService.NAME)
public class WorkflowStatusServiceBean implements WorkflowStatusService {


    @Inject
    WorkflowManagerConfig workflowManagerConfig

    public WorkflowManagerConfig getWorkflowManagerConfig() {
        return workflowManagerConfig
    }

    def LoginToWorkflowManager(OkHttpClient okHttpClient, String archive) {

        ConfigService configServiceBean = AppBeans.get(ConfigService.class)
        DatabaseService databaseService = AppBeans.get(DatabaseService.class)

        def conn = new ConnectionParameters()
        conn.client = okHttpClient
        conn.url = workflowManagerConfig.hostName
        conn.port = workflowManagerConfig.port
        conn.user = workflowManagerConfig.userName
        conn.password = workflowManagerConfig.password
        conn.domain = archive

        log.debug("hostname: ${conn.url}")
        log.debug("port: ${conn.port}")
        log.debug("user: ${conn.user}")
        log.debug("password: ${conn.password}")
        log.debug("domain: ${conn.domain}")

        try {
            // Fyr denne af - hermed valideres parametre
            conn.exec()

            def login = new CommonLogin()
            // Vigtig for at bruge samme session
            login.setConnectionparameters(conn)
            login.client = okHttpClient

            // Log nu ind med parametre
            login.exec()

            return conn

        } catch (RuntimeException e) {
            log.error("Runtime exception during login to Workflow Manager: ${e.message}", e)
            throw e
        } catch (Exception e) {
            log.error("Unexpected error during login to Workflow Manager: ${e.message}", e)
            throw new RuntimeException("Unexpected error during login to Workflow Manager", e)
        }

    }

    @Override
    def getWorkflowStatus(String archive, String barcode) {


        OkHttpClient okHttpClient

        if (workflowManagerConfig.okHttpLogging) {
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor()
            // Vi logger alt, for bedre at kunne fejlfinde
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY)
            okHttpClient = new OkHttpClient.Builder()
                    .cookieJar(new SimpleOkHttpCookieJar())
            // Sikrer at al HTTP kommunikation bliver logget - se https://github.com/square/okhttp/tree/master/okhttp-logging-interceptor
                    .addInterceptor(loggingInterceptor)
                    .build()
        } else {
            okHttpClient = new OkHttpClient.Builder()
                    .cookieJar(new SimpleOkHttpCookieJar())
                    .build()
        }

        ConnectionParameters conn = LoginToWorkflowManager(okHttpClient, archive)

        def workflowStatus = new WorkflowStatus()
        workflowStatus.client = okHttpClient
        workflowStatus.connectionparameters = conn
        workflowStatus.barcode = barcode
        workflowStatus.applicationid = workflowManagerConfig.getApplicationIdAlias()

        workflowStatus.exec()

        return ["wfTaskName": workflowStatus.wfTaskName, "wfStatus": workflowStatus.wfStatus, "editorsResolved": workflowStatus.editorsResolved, "editorsLastModified": workflowStatus.editorsLastModified, "message": workflowStatus.errordescription, "responseJson": workflowStatus.responseJson]

    }
}