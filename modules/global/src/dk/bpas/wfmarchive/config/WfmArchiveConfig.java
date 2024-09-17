package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.DefaultBoolean;
import com.haulmont.cuba.core.config.defaults.DefaultInteger;
import com.haulmont.cuba.core.config.defaults.DefaultString;
import com.haulmont.cuba.core.config.type.Factory;
import com.haulmont.cuba.core.config.type.StringListTypeFactory;

import java.util.List;

@Source(type = SourceType.DATABASE)
public interface WfmArchiveConfig extends Config {

    @Property("wfmarchive.isDisplayOrganization")
    @DefaultBoolean(true)
    boolean isDisplayOrganization();

    @Property("wfmarchive.isUseArchiveRolesForAccess")
    @DefaultBoolean(false)
    boolean isUseArchiveRolesForAccess();

    @Property("wfmarchive.manualupload.validextensions")
    @DefaultString(".pdf|.eml")
    @Factory(factory = StringListTypeFactory.class)
    List<String> getPermittedExtensions();

    @Property("wfmarchive.isSetTenantToDefaultInFolderDisplay")
    @DefaultBoolean(false)
    boolean isSetTenantToDefaultInFolderDisplay();

    @Property("wfmarchive.isUseKeyCloakToLogin")
    @DefaultBoolean(false)
    boolean isUseKeyCloakToLogin();

    @Property("wfmarchive.isUseOrganization")
    @DefaultBoolean(false)
    boolean isUseOrganization();

    @Property("wfmarchive.rest.maxFileSizeInMb")
    @DefaultInteger(30)
    int restMaxFileSizeInMb();

}