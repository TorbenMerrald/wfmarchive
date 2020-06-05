package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;
import com.haulmont.cuba.core.global.Secret;

@Source(type = SourceType.DATABASE)
public interface ISeriesConfig extends Config {

    @Property("iseries.username")
    @Default("ServiceUser")
    String getUserName();

    @Property("iseries.password")
    @Secret
    String getPassword();

    @Property("iseries.jdbcurl")
    @Default("jdbc:as400://***REMOVED_IP***/CUBATEST;libraries=CUBATEST")
    String getJdbcUrl();

    @Property("iseries.driverclassname")
    @Default("com.ibm.as400.access.AS400JDBCDriver")
    String getJdbcDriverClassName();

    @Property("iseries.documentmigrationtable")
    @Default("MLTBPASCPY.RTVITMPB")
    String getDocumentMigrationTable();

    @Property("iseries.documentmigrationblobtable")
    @Default("MLTBPASCPY.RTVBLBPB")
    String getDocumentMigrationBlobTable();



}