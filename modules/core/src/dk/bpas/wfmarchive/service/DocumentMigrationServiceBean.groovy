package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.app.FileStorageAPI
import com.haulmont.cuba.core.global.Configuration
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.GlobalConfig
import com.haulmont.cuba.core.global.Resources
import com.haulmont.cuba.core.sys.AppContext
import com.haulmont.cuba.core.sys.SecurityContext
import com.mongodb.client.MongoDatabase
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FieldType
import groovy.sql.Sql
import org.apache.commons.io.FileUtils
import org.apache.tika.Tika
import org.bson.Document
import org.slf4j.Logger
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.sql.Blob
import java.sql.Connection
import java.util.concurrent.*

@Service(DocumentMigrationService.NAME)
public class DocumentMigrationServiceBean implements DocumentMigrationService {

    @Inject
    SqlDataService sqlDataService
    @Inject
    ArchiveService archiveService
    @Inject
    DatabaseService databaseService
    @Inject
    DataManager dataManager
    @Inject
    Logger log
    @Inject
    MongoService mongoService

    @Inject
    PdfService pdfService
    @Inject
    Configuration configuration
    @Inject
    Resources resources
    @Inject
    FileStorageAPI fileStorageAPI
    @Inject
    ISeriesConfig iSeriesConfig

    def ExecAllTenants(String nRows, String isDemo) {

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

                if (database.isRunMigrationAgents) {

                    if (database.iseriesLibrary == null) {

                        log.warn("iSeries WFM Archive data library has not been configured")

                    } else {

                        log.info("Migrating tenant: ${tenantEntity.name}, database: ${database.name}, nRows: ${nRows}")
                        Exec(tenantEntity.tenantId, database.name, nRows, isDemo)
                        log.info("Finished migrating tenant: ${tenantEntity.tenantId}, database: ${database.name}")

                        nDatabases = nDatabases + 1

                    }

                }

            }

            nTenants = nTenants + 1

        }


        return "Ran document migration agent on ${nTenants} tenants with ${nDatabases} migration enabled databases"

    }

    /**
     * Migrate archived files from iSeries
     * @param tenant - Like "default"
     * @param databaseName - Like "Invoice"
     * @param nRows - Like "1000"
     * @param isDemo - Set to TRUE if demo attachments should be used instead of the original file
     */
    @Override
    def Exec(String tenant, String databaseName, String nRows, String isDemo) {

        if (!tenant) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant")
        }

        Database thisDatabase = databaseService.getDatabase(tenant, databaseName)

        if (thisDatabase.getIsRunMigrationAgents()) {

            def docMigrationTable = thisDatabase.iseriesLibrary + "." + iSeriesConfig.documentMigrationTable
            def docMigrationBlobTable = thisDatabase.iseriesLibrary + "." + iSeriesConfig.documentMigrationBlobTable

            log.info("Migrating tenant: ${tenant}, database: ${databaseName}, nRows: ${nRows}, isDemo: ${isDemo}, docMigrationTable: ${docMigrationTable}, docMigrationBlobTable: ${docMigrationBlobTable}")
            def message = ExecOnSpecifiedTables(tenant, databaseName, nRows, isDemo, docMigrationTable, docMigrationBlobTable, null, null)
            log.info("Finished migrating tenant: ${tenant}, database: ${databaseName}")
            return message
        } else {
            return "Migration agent is disabled for this database"
        }


    }

    /**
     * Migrate archived files from iSeries
     * @param tenant - Like "default"
     * @param databaseName - Like "Invoice"
     * @param nRows - Like "1000"
     * @param isDemo - Set to TRUE if demo attachments should be used instead of the original file
     * @param fromSortDate - 20220101
     * @param toSortDate - 20220131
     */
    @Override
    def ExecBySortDate(String tenant, String databaseName, String nRows, String isDemo, String fromSortDate, String toSortDate) {

        if (!tenant) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant")
        }

        Database thisDatabase = databaseService.getDatabase(tenant, databaseName)

        if (thisDatabase.getIsRunMigrationAgents()) {

            def docMigrationTable = thisDatabase.iseriesLibrary + "." + iSeriesConfig.documentMigrationTable
            def docMigrationBlobTable = thisDatabase.iseriesLibrary + "." + iSeriesConfig.documentMigrationBlobTable

            ExecOnSpecifiedTables(tenant, databaseName, nRows, isDemo, docMigrationTable, docMigrationBlobTable, fromSortDate, toSortDate)
        }


    }


    private def ExecOnSpecifiedTables(String tenant, String databaseName, String nRows, String isDemo, String table, String tableBlob, String fromSortDate, String toSortDate) {

        SecurityContext securityContext = AppContext.getSecurityContext();

        Connection conn = null

        if (!tenant) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant")
        }

        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
        Database thisDatabase = databaseService.getDatabase(tenant, databaseName)

        def counter = 0

        // Multi-threading setup
        int numberOfThreads = 10; // Adjust as necessary
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        List<Future<Integer>> futures = new ArrayList<>();


        try {

            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            // Define the SELECT for the documents which we want to retrieve
            def selectDocuments

            if ((fromSortDate && toSortDate)) {
                selectDocuments = "SELECT " +
                        "ID, ARCHIVE, ITMREF, WFMDOCTYPE," +
                        " WFMSTATUS, WFMVALUES, WFMDATAB, FILETYPE" +
                        " FROM ${table} WHERE WFMSTATUS = 10 AND WFMDATAB = '${databaseName}'" +
                        " AND (SORTDATE >= '${fromSortDate}' AND SORTDATE <= '${toSortDate}') " +
                        " ORDER BY SORTDATE DESC FETCH FIRST ${nRows} ROWS ONLY"

            } else {
                selectDocuments = "SELECT " +
                        "ID, ARCHIVE, ITMREF, WFMDOCTYPE," +
                        " WFMSTATUS, WFMVALUES, WFMDATAB, FILETYPE" +
                        " FROM ${table} WHERE WFMSTATUS = 10 AND WFMDATAB = '${databaseName}' ORDER BY SORTDATE DESC FETCH FIRST ${nRows} ROWS ONLY"
            }


            // Now fire and treat each row
            log.info(selectDocuments)


            def record = sql.eachRow(selectDocuments) {row ->


                Callable<Integer> task = ({->

                    AppContext.setSecurityContext(securityContext);

                    log.info(" -> Start on new document")

                    def successfulConversion = false

                    InputStream is

                    try {

                        String docType
                        docType = row.WFMDOCTYPE.trim()
                        if (docType == "") {
                            Document meta = archiveService.getMetadataFromJson(row.WFMVALUES)
                            docType = meta.getString("itemtype").trim()
                        }

                        // Polling over every defined
                        Database databaseInstance = dataManager.load(Database.class)
                                .query('select e from wfmarchive_Database e where e.tenantId = :tenant and e.name = :database')
                                .parameter("tenant", tenant)
                                .parameter("database", databaseName)
                                .view("database-view")
                                .one()

                        if (!databaseInstance) {
                            throw new RuntimeException("The database ${databaseName} has not been configured ...")
                        }

                        def documentTypeList = dataManager.load(DocumentType.class)
                                .query('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database = :database and e.name = :documenttype')
                                .parameter("tenant", tenant)
                                .parameter("database", databaseInstance)
                                .parameter("documenttype", docType)
                                .view("documentType-view")
                                .list()


                        if (documentTypeList) {
                            DocumentType documentTypeInstance = documentTypeList[0]
                            if (documentTypeInstance.enabled) {

                                log.info("Ready to retrieve row with BLOB")
                                def selectBlob = "SELECT ID, DOCBLOB FROM ${tableBlob} WHERE ID = ?"
                                log.info(selectBlob)

                                def preparedSelect = sql.getConnection().prepareStatement(selectBlob)
                                preparedSelect.setLong(1, row.ID)
                                def resultSet = preparedSelect.executeQuery()
                                log.info("After select")
                                // def selectBlob = "SELECT ID, DOCBLOB FROM " + tableBlob + " WHERE ID = " + row.ID


                                //   sql.query(selectBlob) {resultSet ->

                                if (resultSet.next()) {

                                    log.info("After return of row with BLOB - Now ready to retrieve BLOB")

                                    Blob blobData = resultSet.getBlob("DOCBLOB")
                                    is = blobData.getBinaryStream()

                                    log.info("Finished retrieving BLOB")

                                    String filename
                                    String contentType

                                    // Converting TIF to PDF, if this is configured - Default it IS
                                    if (row.FILETYPE.toString().trim().toUpperCase() == "TIF" && thisDatabase.iseriesIsConvertAllTifToPdf()) {

                                        // Will then be TIF
                                        log.info("Converting TIF file to PDF for ID ${row.ID}")
                                        // The TIF conversion only works on local files, so we need to prepare these
                                        String tempDir = configuration.getConfig(GlobalConfig.class).getTempDir()
                                        String tempFileTif = File.createTempFile("prefix", ".tif", new File(tempDir))
                                        String tempFilePdf = tempFileTif.replace(".tif", ".pdf")
                                        FileUtils.copyInputStreamToFile(is, new File(tempFileTif))
                                        is.close()

                                        // And now for the conversion on local files
                                        pdfService.Convert(tempFileTif, tempFilePdf)

                                        // Then open the PDF as an InputStream
                                        is = FileUtils.openInputStream(new File(tempFilePdf))
                                        filename = row.ITMREF + ".pdf"

                                    } else {
                                        def extension = row.FILETYPE.toString().trim().toUpperCase()
                                        filename = row.ITMREF + "." + extension
                                    }

                                    Tika tika = new Tika()
                                    // Just detect mimetype from filename
                                    log.info("Before detect of contenttype with TIKA")
                                    contentType = tika.detect(filename)
                                    log.info("After detect of contenttype")

                                    if (isDemo.toUpperCase() == "TRUE") {
                                        if (documentTypeInstance.getDemofile()) {
                                            is = fileStorageAPI.openStream(documentTypeInstance.getDemofile())
                                        }
                                    }

                                    archiveService.AddDocument(tenant, mongoDatabase, documentTypeInstance, is, filename,
                                            contentType, archiveService.getMetadataFromJson(row.WFMVALUES), false)

                                    // Remember to close the inputstream
                                    is.close()
                                    blobData.free()
                                    resultSet.close()

                                    // Now update the status, so that we know that the file has been migrated
                                    String updateSql = "UPDATE ${table} SET WFMSTATUS = 20 WHERE ID = ${row.ID}"
                                    log.info("Ready to call SQL")
                                    log.info(updateSql)
                                    sql.execute(updateSql)
                                    log.info("Finished SQL")

                                    successfulConversion = true

                                } else {

                                    def message = "Unable to find blob record for ID: ${row.ID}"
                                    log.warn(message)

                                    // Now update the status, so that we know that the file has been migrated
                                    String updateSql = "UPDATE ${table} SET WFMSTATUS = 29, MESSAGE='${message}' WHERE ID = ${row.ID}"
                                    log.info(updateSql)
                                    sql.execute(updateSql)

                                    successfulConversion = false

                                }

                                // }


                            } else {
                                log.warn("The documenttype ${docType} is NOT enabled - the document with ID: ${row.ID} is not imported")

                                // Now update the status, so that we know that the there has been an error when converting this document
                                String errorMessage = "The documenttype ${docType} is NOT enabled - the document with ID: ${row.ID} is not imported"
                                String updateSql = "UPDATE ${table} SET WFMSTATUS = 29, MESSAGE = '" + errorMessage + "' WHERE ID = ${row.ID}"
                                log.info(updateSql)
                                sql.execute(updateSql)

                                successfulConversion = false

                            }
                        } else {

                            log.warn("The documenttype ${docType} does not exist - trying to create it")

                            // Creating a disabled documentType, so that it is easy to move on
                            DocumentType documentType = dataManager.create(DocumentType.class)
                            documentType.tenantId = tenant
                            documentType.database = databaseInstance
                            documentType.name = docType
                            documentType.enabled = false
                            dataManager.commit(documentType)

                            // Now also create fields
                            Document metaData = archiveService.getMetadataFromJson(row.WFMVALUES)
                            metaData.each {field ->

                                DocumentFields documentFields = dataManager.create(DocumentFields.class)
                                documentFields.tenantId = tenant
                                documentFields.documenttype = documentType
                                documentFields.name = field.key
                                documentFields.required = false

                                switch (field.value.getClass().getSimpleName()) {
                                    case 'String':
                                        documentFields.fieldtype = FieldType.TEXT
                                        break
                                    case 'Double':
                                        documentFields.fieldtype = FieldType.DOUBLE
                                        break
                                    case 'Date':
                                        documentFields.fieldtype = FieldType.DATE
                                        break
                                    default:
                                        documentFields.fieldtype = FieldType.TEXT
                                }

                                dataManager.commit(documentFields)

                            }

                            successfulConversion = false
                        }

                        return successfulConversion

                    } catch (RuntimeException ex) {
                        log.warn(ex.getMessage())

                        // Now update the status, so that we know that the there has been an error when converting this document
                        String errorMessage = ex.getMessage()?.take(256)
                        errorMessage = errorMessage.replace("'", "#")
                        String updateSql = "UPDATE ${table} SET WFMSTATUS = 29, MESSAGE = '" + errorMessage + "' WHERE ID = ${row.ID}"
                        log.info(updateSql)
                        sql.execute(updateSql)

                        successfulConversion = false

                        return successfulConversion

                    } finally {
                        if (is != null) {
                            is.close()
                        }
                    }


                });

                Future<Integer> future = executor.submit(task);
                futures.add(future);
            }

            // Gather results and close resources
            for (Future<Integer> future : futures) {
                try {
                    counter += future.get();
                } catch (ExecutionException e) {
                    log.error("Error processing a document", e);
                }
            }

            return "Migrated ${counter} documents"

        }

        catch (RuntimeException | InterruptedException ex) {

            throw ex
        }

        finally {

            executor.shutdown()  // Always shutdown the executor
            conn?.close()
        }

    }


}