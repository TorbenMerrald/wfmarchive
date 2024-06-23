package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;
import com.haulmont.cuba.core.config.defaults.DefaultBoolean;
import com.haulmont.cuba.core.config.defaults.DefaultInt;
import com.haulmont.cuba.core.global.Secret;

@Source(type = SourceType.DATABASE)
public interface WorkflowManagerConfig extends Config {

    @Property("workflowmanager.hostname")
    @Default("http://localhost")
    String getHostName();

    @Property("workflowmanager.port")
    @Default("8080")
    String getPort();

    @Property("workflowmanager.okhttp3.callTimeoutSeconds")
    @DefaultInt(20)
    int getCallTimeoutSeconds();

    @Property("workflowmanager.okhttp3.connectTimeoutSeconds")
    @DefaultInt(20)
    int getConnectTimeoutSeconds();

    @Property("workflowmanager.okhttp3.logging")
    @DefaultBoolean(false)
    Boolean getOkHttpLogging();


    @Property("workflowmanager.username")
    @Default("BPA System")
    String getUserName();

    @Property("workflowmanager.password")
    @Secret
    @Default("archive")
    String getPassword();

    @Property("workflowmanager.applicationidalias")
    @Default("Kreditorbilag")
    String getApplicationIdAlias();

    // @Property("workflowmanager.applicationid")
}