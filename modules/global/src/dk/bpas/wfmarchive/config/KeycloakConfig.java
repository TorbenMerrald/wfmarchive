package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;
import com.haulmont.cuba.core.global.Secret;

@Source(type = SourceType.DATABASE)
public interface KeycloakConfig extends Config {

    @Default("0fa2b1a5-1d68-4d69-9fbd-dff348347f93")
    @Property("keycloak.defaultGroupId")
    String getDefaultGroupId();

    @Default("system-full-access")
    @Property("keycloak.defaultRoleCode")
    String getDefaultRoleCode();

    @Property("keycloak.realm")
    String getKeycloakRealm();

    @Property("keycloak.clientId")
    String getKeycloakClientId();

    @Property("keycloak.clientSecret")
    @Secret
    String getKeycloakClientSecret();

    @Property("keycloak.baseUrl")
    String getBaseUrl();

    @Default("http://localhost:8080/app")
    @Property("keycloak.redirectUri")
    String getRedirectUri();

    @Property("keycloak.adminUser")
    String getAdminUser();

    @Property("keycloak.adminPassword")
    @Secret
    String getAdminPassword();

}