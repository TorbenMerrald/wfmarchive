package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;
import com.haulmont.cuba.core.config.defaults.DefaultBoolean;
import com.haulmont.cuba.core.config.type.Factory;
import com.haulmont.cuba.core.config.type.StringListStringify;
import com.haulmont.cuba.core.config.type.StringListTypeFactory;
import com.haulmont.cuba.core.config.type.Stringify;
import com.haulmont.cuba.core.global.Secret;

import java.util.List;

@Source(type = SourceType.DATABASE)
public interface ISeriesConfig extends Config {

    @Property("iseries.jdbc.username")
    @Default("ServiceUser")
    String getUserName();

    @Property("iseries.jdbc.password")
    @Secret
    String getPassword();

    @Property("iseries.jdbc.jdbcurl")
    @Default("jdbc:as400://***REMOVED_IP***;prompt=false")
    String getJdbcUrl();

    @Property("iseries.jdbc.driverclassname")
    @Default("com.ibm.as400.access.AS400JDBCDriver")
    String getJdbcDriverClassName();

    @Property("iseries.migration.documentmigrationtable")
    @Default("RTVITMPB")
    String getDocumentMigrationTable();

    @Property("iseries.migration.documentmigrationblobtable")
    @Default("RTVBLBPB")
    String getDocumentMigrationBlobTable();

    @Property("iseries.integration.documentintegrationtable")
    @Default("ARCITMPA")
    String getDocumentIntegrationTable();

    @Property("iseries.integration.documentintegrationblobtable")
    @Default("ARCBLBPA")
    String getDocumentIntegrationBlobTable();

    @Property("iseries.integration.documentworkflowtable")
    @Default("ALLITMPA")
    String getDocumentWorkflowTable();

    @Property("iseries.integration.storedprocedureslibrary")
    @Default("MLTBPASUTL")
    String getStoredProceduresLibrary();

    @Property("iseries.integration.isConvertAllTifToPdf")
    @DefaultBoolean(true)
    boolean isConvertAllTifToPdf();

    @Property("iseries.integration.documentworkflowvalidtypes")

    @Factory(factory = StringListTypeFactory.class)
    @Stringify(stringify = StringListStringify.class)
    @Default("vendorinvoice|vendorinvoiceEDI")
    List<String> getValidDocumentList();

    ;

    @Property("iseries.integration.preprocess")
    @Default("START_DOC_ON_WFM_WORKFLOW")
    String getPreprocessName();

    @Property("iseries.integration.wfmworkflow")
    @Default("O")
    String getWorkflowManagerWorkflow();

}