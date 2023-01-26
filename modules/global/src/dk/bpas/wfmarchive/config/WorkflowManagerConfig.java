package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;
import com.haulmont.cuba.core.global.Secret;

@Source(type = SourceType.DATABASE)
public interface WorkflowManagerConfig extends Config {

    @Property("workflowmanager.hostname")
    @Default("http://localhost")
    String getHostName();

    @Property("workflowmanager.port")
    @Default("8080")
    String getPort();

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