package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.DefaultBoolean;

@Source(type = SourceType.DATABASE)
public interface WfmArchiveConfig extends Config {

    @Property("wfmarchive.isDisplayOrganization")
    @DefaultBoolean(true)
    boolean isDisplayOrganization();

    @Property("wfmarchive.isUseArchiveRolesForAccess")
    @DefaultBoolean(false)
    boolean isUseArchiveRolesForAccess();


}