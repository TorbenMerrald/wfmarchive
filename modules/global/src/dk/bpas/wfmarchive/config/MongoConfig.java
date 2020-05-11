package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;

@Source(type = SourceType.DATABASE)
public interface MongoConfig extends Config {

    @Property("mongodb.uri")
    @Default("mongodb://localhost:27017")
    String getMongoUri_From();

    @Property("mongodb.uri_to")
    @Default("mongodb://localhost:27017")
    String getMongoUri_To();


    @Property("mongodb.username")
    @Default("")
    String getUserName();

    @Property("mongodb.password")
    @Default("")
    String getPassword();

  /*  @Property("mongodb.databasename")
    @Default("cuba")
    String getDatabaseName();*/

    @Property("mongodb.dateformat")
    @Default("dd-MM-yyyy")
    String getDateFormat();

}