package dk.bpas.wfmarchive.service


import com.haulmont.cuba.core.global.Configuration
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


    /**
     * Start documents on a workflow in Workflow Manager
     * @param databaseName - Like "Invoice"
     */
    @Override
    def Exec(String tenant, String databaseName) {

        Connection conn = null

        def counter = 0

        try {

            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            Database thisDatabase = databaseService.getDatabase(tenant, databaseName)

            if (!thisDatabase) {
                throw new RuntimeException("The database was not found using: tenant ${tenant}, database ${databaseName}")
            }

            if (thisDatabase.getIsRunIntegrationAgents()) {

                String table = thisDatabase.iseriesLibrary + "." + iSeriesConfig.documentWorkflowTable
                // Define the SELECT for the documents which we want to retrieve
                def selectDocuments = "SELECT ID, ARCHIVE, BARCODE, FLOWNAME, STATUS FROM ${table} WHERE STATUS = 0"

                // Now fire and treat each row
                log.info(selectDocuments)

                def rows = sql.rows(selectDocuments.toString())

                String message = "Found ${rows.size()} records to process"

                rows.each {row ->

                    try {

                        archiveService.StartDocumentOnPostProcess(databaseName, row.ARCHIVE.trim(), row.BARCODE.trim(), thisDatabase.iseriesPreprocess, row.FLOWNAME.trim())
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
                    message = "Started ${counter} documents on workflow"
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