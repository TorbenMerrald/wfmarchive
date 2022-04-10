package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.global.Configuration
import com.haulmont.cuba.core.global.DataManager
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.entity.Database
import groovy.sql.Sql
import org.slf4j.Logger;
import org.springframework.stereotype.Service;

import javax.inject.Inject
import java.sql.Connection;

@Service(ISeriesIntegrationService.NAME)
public class ISeriesIntegrationServiceBean implements ISeriesIntegrationService {

    @Inject
    SqlDataService sqlDataService
    @Inject
    ArchiveService archiveService
    @Inject
    Logger log
    @Inject
    MongoService mongoService
    @Inject
    Configuration configuration
    @Inject
    DatabaseService databaseService
    @Inject
    ISeriesConfig iSeriesConfig
    @Inject
    DataManager dataManager


    /**
     * Start documents on a workflow in Workflow Manager
     * @param databaseName - Like "Invoice"
     */
    @Override
    def ExecAllTenants() {

        def nTenants = 0
        def nDatabases = 0

        // Polling over all tenants
        def tenantList = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e')
                .list()

        tenantList.each {Tenant tenantEntity ->

            // Polling over all databases for this tenants
            def databaseList = dataManager.load(Database.class)
                    .query('select e from wfmarchive_Database e where e.tenantId = :tenant')
                    .parameter("tenant", tenantEntity.tenantId)
                    .list()

            databaseList.each {Database database ->

                if (database.isRunIntegrationAgents) {

                    if (database.iseriesLibrary == null) {

                        log.warn("iSeries WFM Archive data library has not been configured")

                    } else {

                        log.info("Integration tenant: ${tenantEntity.name}, database: ${database.name}, nRows: ${nRows}")
                        Exec(tenantEntity.tenantId, database.name)
                        log.info("Finished integrating tenant: ${tenantEntity.tenantId}, database: ${database.name}")

                        nDatabases = nDatabases + 1

                    }

                }

            }

            nTenants = nTenants + 1

        }


        return "Ran integration agent on ${nTenants} tenants with ${nDatabases} integration enabled databases"
    }

    @Override
    def Exec(String tenant, String databaseName) {

        if (!tenant) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant")
        }

        Database thisDatabase = databaseService.getDatabase(tenant, databaseName)

        if (thisDatabase.getIsRunIntegrationAgents()) {

            def docIntegrationTable = thisDatabase.iseriesLibrary + "." + iSeriesConfig.documentIntegrationTable

            ExecOnSpecifiedTables(tenant, databaseName, docIntegrationTable)
        }

    }

    @Override
    def ExecOnSpecifiedTables(String tenant, String database, String table) {

        Connection conn = null

        def counter = 0

        try {

            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            Database thisDatabase = databaseService.getDatabase(tenant, database)

            if (!thisDatabase) {
                throw new RuntimeException("The database was not found using: tenant ${tenant}, database ${database}")
            }

            if (thisDatabase.getIsRunIntegrationAgents()) {

                // String table = thisDatabase.iseriesLibrary + "." + iSeriesConfig.documentWorkflowTable
                // Define the SELECT for the documents which we want to retrieve
                def selectDocuments = "SELECT ID, ARCHIVE, BARCODE, FLOWNAME, STATUS FROM ${table} WHERE STATUS = 0"

                // Now fire and treat each row
                log.info(selectDocuments)

                def rows = sql.rows(selectDocuments.toString())

                String message = "Found ${rows.size()} records to process"

                rows.each {row ->

                    try {

                        archiveService.StartDocumentOnPostProcess(tenant, database, row.ARCHIVE.trim(), row.BARCODE.trim(), thisDatabase.iseriesPreprocess, row.FLOWNAME.trim())
                        counter = counter + 1

                        // Now update the status, so that we know that the file has been migrated
                        String updateSql = "UPDATE ${table} SET STATUS = 10 WHERE ID = ${row.ID}"
                        log.info(updateSql)
                        sql.execute(updateSql)


                    } catch (RuntimeException ex) {
                        log.warn(ex.getMessage())
                    }

                }

                if (counter > 0) {
                    message = "Started ${counter} documents on workflow for tenant: ${tenant}, database: ${database}"
                }

                log.info(message)

                return message

            }


        }

        catch (RuntimeException ex) {

            throw ex
        }

        finally {
            conn?.close()
        }

    }
}