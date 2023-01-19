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
        return conn

    }

    @Override
    def getWorkflowStatus(String archive, String barcode) {


        OkHttpClient okHttpClient

        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor()

        // Vi logger alt, for bedre at kunne fejlfinde
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY)

        okHttpClient = new OkHttpClient.Builder()
                .cookieJar(new SimpleOkHttpCookieJar())
        // Sikrer at al HTTP kommunikation bliver logget - se https://github.com/square/okhttp/tree/master/okhttp-logging-interceptor
                .addInterceptor(loggingInterceptor)
                .build()

        ConnectionParameters conn = LoginToWorkflowManager(okHttpClient, archive)

        def workflowStatus = new WorkflowStatus()
        workflowStatus.client = okHttpClient
        workflowStatus.connectionparameters = conn
        workflowStatus.barcode = barcode
        workflowStatus.applicationid = workflowManagerConfig.getApplicationIdAlias()

        workflowStatus.exec()

        log.info(workflowStatus.dump())

        if (workflowStatus.requeststatus == 'true') {
            log.info("Successfully retrieved the workflow status for the document")
            return workflowStatus.wfTaskName
        } else {
            log.error(workflowStatus.errordescription)
            throw new RuntimeException(workflowStatus.errordescription)
        }

    }
}