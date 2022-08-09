package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;

@Source(type = SourceType.DATABASE)
public interface MongoConfig extends Config {

    @Property("mongodb.primary.uri")
    @Default("mongodb://localhost:27017")
    String getMongoUri();

    @Property("mongodb.readonly.uri")
    @Default("mongodb://localhost:27017")
    String getMongoReadOnlyUri();

    @Property("mongodb.migration.uri_to")
    @Default("mongodb://localhost:27017")
    String getMongoUri_To();

    @Property("mongodb.primary.dateformat")
    @Default("dd-MM-yyyy")
    String getDateFormat();

}