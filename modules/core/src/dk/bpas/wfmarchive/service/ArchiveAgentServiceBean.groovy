package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.core.sys.AppContext
import com.haulmont.cuba.core.sys.SecurityContext
import com.mongodb.client.FindIterable
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import com.mongodb.client.model.Updates
import com.mongodb.client.result.UpdateResult
import dk.bpas.wfmarchive.entity.*
import groovy.sql.Sql
import groovy.time.TimeCategory
import groovy.util.logging.Slf4j
import org.bson.Document
import org.bson.conversions.Bson
import org.bson.json.Converter
import org.bson.json.JsonWriterSettings
import org.bson.json.StrictJsonWriter
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.sql.Connection
import java.sql.PreparedStatement
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicInteger

import static com.mongodb.client.model.Filters.*

@Slf4j
@Service(ArchiveAgentService.NAME)
public class ArchiveAgentServiceBean implements ArchiveAgentService {

    public static final String DB2DELETETABLE = "WFMDELPA"

    @Inject
    DataManager dataManager
    @Inject
    Persistence persistence
    @Inject
    MongoService mongoService
    @Inject
    ArchiveService archiveService;
    @Inject
    Metadata metadata
    @Inject
    DatabaseService databaseService

    EntityManager em
    @Inject
    SqlDataService sqlDataService


    def RecalculateAllFolders(String fromDateYYYYMMDD, String toDateYYYYMMDD, String daysThresholdStr, String documentLimitStr, String threadPoolSizeStr) {

        int countAll = 0

        Transaction tx = null
        try {
            tx = persistence.createTransaction()
            em = persistence.getEntityManager()

            // Fetching all tenantIds
            List<Tenant> tenants = fetchTenants()

            tenants.each {Tenant tenant ->
                // Fetching databases for current tenant
                List<Database> databases = fetchDatabasesByTenant(tenant)

                databases.each {Database database ->
                    RecalculateAllFolders(tenant.tenantId, database.name, fromDateYYYYMMDD, toDateYYYYMMDD, daysThresholdStr, documentLimitStr, threadPoolSizeStr)
                }
            }

            tx.commit()
        } catch (Exception e) {
            log.error("An error has occurred while recalculating folders", e.getMessage())
            throw e
        } finally {
            if (tx != null) tx.end()
        }

        return "Finished recalculating folders"
    }


    def RecalculateAllFolders(String tenant, String databaseName, String fromDateYYYYMMDD, String toDateYYYYMMDD, String daysThresholdStr, String documentLimitStr, String sThreadPoolSize) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd")
            LocalDate fromDate = LocalDate.parse(fromDateYYYYMMDD, formatter)
            Date fromDateAsDate = Date.from(fromDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant())

            LocalDate toDate = LocalDate.parse(toDateYYYYMMDD, formatter)
            Date toDateAsDate = Date.from(toDate.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant())

            int daysThreshold = Integer.parseInt(daysThresholdStr)
            int documentLimit = Integer.parseInt(documentLimitStr)

            LocalDate thresholdDate = LocalDate.now().minusDays(daysThreshold)
            Date thresholdDateAsDate = Date.from(thresholdDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant())

            List<Database> databaseList = dataManager.load(Database.class)
                    .query("select e from wfmarchive_Database e where e.tenantId=:tenant and e.name=:db")
                    .parameter("tenant", tenant)
                    .parameter("db", databaseName)
                    .view("database-view")
                    .list()

            def countAll = new AtomicInteger()
            SecurityContext securityContext = AppContext.getSecurityContext()

            // Create an ExecutorService with an appropriate thread pool size
            int threadPoolSize = sThreadPoolSize.toInteger() // Adjust based on system capacity
            ExecutorService executorService = Executors.newFixedThreadPool(threadPoolSize)
            List<Future<Void>> futures = []

            databaseList.each {Database database ->
                log.info("Starting to recalculate all folders for the database ${database.name}")
                Transaction tx = persistence.createTransaction()
                try {
                    MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name) as MongoDatabase
                    if (mongoDatabase) {
                        MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")
                        int skip = 0
                        boolean moreDocuments = true

                        while (moreDocuments && countAll.get() < documentLimit) {
                            int remainingLimit = documentLimit - countAll.get()
                            MongoCursor<Document> iterator = fsFilesCollection.find(
                                    and(
                                            gte("uploadDate", fromDateAsDate),
                                            lte("uploadDate", toDateAsDate),
                                            or(
                                                    eq("foldersLastCalculated", null),
                                                    lt("foldersLastCalculated", thresholdDateAsDate)
                                            )
                                    )
                            ).skip(skip).limit(Math.min(remainingLimit, 500)).iterator()
                            // Process in smaller batches of up to 1000

                            def count = new AtomicInteger()
                            moreDocuments = false

                            while (iterator.hasNext()) {
                                moreDocuments = true
                                Document doc = iterator.next()
                                Document metaData = doc.get("metadata") as Document
                                def documentType = metaData.getString("documentType")
                                def documentId = doc.getObjectId("_id")

                                Future<Void> future = executorService.submit({
                                    try {
                                        AppContext.setSecurityContext(securityContext)
                                        log.debug("Processing document with ID: ${documentId} and type: ${documentType}")
                                        archiveService.UpdateFolder(tenant, databaseName, documentType, fsFilesCollection, documentId)
                                        log.debug("Folders updated for document with ID: ${documentId}")
                                        return null
                                    } catch (Exception e) {
                                        log.error("Error updating folder for document ${documentId}: ${e.message}", e)
                                        throw e
                                    }
                                } as Callable<Void>)

                                futures.add(future)
                                count.incrementAndGet()
                                countAll.incrementAndGet()

                                // Log progress every 100 documents
                                if (count.get() % 100 == 0) {
                                    log.info("Processed ${count.get()} documents for ${database.name} so far")
                                }

                                // Stop if the overall document limit is reached
                                if (countAll.get() >= documentLimit) {
                                    moreDocuments = false
                                    break
                                }
                            }

                            skip += Math.min(remainingLimit, 1000)
                        }

                    }
                    tx.commit()
                } catch (Exception e) {
                    log.error("Error processing database ${database.name}: ${e.message}", e)
                } finally {
                    tx.end()
                }
            }

            // Wait for all futures to complete
            for (Future<Void> future : futures) {
                try {
                    future.get()
                } catch (Exception e) {
                    log.error("Error waiting for task completion: ${e.message}", e)
                }
            }

            // Shut down the executor service
            executorService.shutdown()
            try {
                if (!executorService.awaitTermination(5, TimeUnit.MINUTES)) {
                    log.error("Executor service did not terminate in 5 minutes. Forcing shutdown...")
                    executorService.shutdownNow()
                    if (!executorService.awaitTermination(5, TimeUnit.MINUTES))
                        log.error("Executor service did not terminate after forced shutdown")
                }
            } catch (InterruptedException ie) {
                executorService.shutdownNow()
                Thread.currentThread().interrupt()
            }

            log.info("Finished recalculating ${countAll.get()} documents in total for tenant ${tenant}")

            return "Finished recalculating ${countAll.get()} documents"
        } catch (Exception e) {
            log.error("Error in RecalculateAllFolders: ${e.message}", e)
            return "An error occurred during recalculation"
        }
    }

    def RecalculateAllFoldersSlow(String tenant, String databaseName, String fromDateYYYYMMDD, String toDateYYYYMMDD, String daysThresholdStr, String documentLimitStr) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd")
            LocalDate fromDate = LocalDate.parse(fromDateYYYYMMDD, formatter)
            Date fromDateAsDate = Date.from(fromDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant())

            LocalDate toDate = LocalDate.parse(toDateYYYYMMDD, formatter)
            Date toDateAsDate = Date.from(toDate.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant())

            int daysThreshold = Integer.parseInt(daysThresholdStr)
            int documentLimit = Integer.parseInt(documentLimitStr)

            LocalDate thresholdDate = LocalDate.now().minusDays(daysThreshold)
            Date thresholdDateAsDate = Date.from(thresholdDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant())

            List<Database> databaseList = dataManager.load(Database.class)
                    .query("select e from wfmarchive_Database e where e.tenantId=:tenant and e.name=:db")
                    .parameter("tenant", tenant)
                    .parameter("db", databaseName)
                    .view("database-view")
                    .list()

            def countAll = new AtomicInteger()

            SecurityContext securityContext = AppContext.getSecurityContext()

            databaseList.each {Database database ->
                log.info("Starting to recalculate all folders for the database ${database.name}")
                Transaction tx = persistence.createTransaction()
                try {
                    MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name) as MongoDatabase
                    if (mongoDatabase) {
                        MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")
                        MongoCursor<Document> iterator = fsFilesCollection.find(
                                and(
                                        gte("uploadDate", fromDateAsDate),
                                        lte("uploadDate", toDateAsDate),
                                        or(
                                                eq("foldersLastCalculated", null),
                                                lt("foldersLastCalculated", thresholdDateAsDate)
                                        )
                                )
                        ).limit(documentLimit).iterator()

                        def count = new AtomicInteger()

                        while (iterator.hasNext()) {
                            Document doc = iterator.next()
                            Document metaData = doc.get("metadata") as Document
                            def documentType = metaData.getString("documentType")
                            def documentId = doc.getObjectId("_id")

                            try {
                                // AppContext.setSecurityContext(securityContext)
                                log.debug("Processing document with ID: ${documentId} and type: ${documentType}")
                                archiveService.UpdateFolder(tenant, databaseName, documentType, fsFilesCollection, documentId)
                                log.debug("Folders updated for document with ID: ${documentId}")
                            } catch (Exception e) {
                                log.error("Error updating folder for document ${documentId}: ${e.message}", e)
                            }

                            count.incrementAndGet()
                            countAll.incrementAndGet()

                            // Log progress every 100 documents
                            if (count.get() % 100 == 0) {
                                log.info("Processed ${count.get()} documents for ${database.name} so far")
                            }
                        }

                        log.info("Processed ${count.get()} documents in ${tenant}, ${databaseName}")
                    }
                    tx.commit()
                } catch (Exception e) {
                    log.error("Error processing database ${database.name}: ${e.message}", e)
                } finally {
                    tx.end()
                }
            }

            log.info("Finished recalculating ${countAll.get()} documents in total for tenant ${tenant}")

            return "Finished recalculating ${countAll.get()} documents"
        } catch (Exception e) {
            log.error("Error in RecalculateAllFolders: ${e.message}", e)
            return "An error occurred during recalculation"
        }
    }


    /**
     * This method is responsible for deleting all marked documents from the database.
     * It cycles through all tenants and their databases, removing documents marked for deletion
     * if they're older than a specified number of days and does not exceed a defined maximum per database.
     *
     * @param nOlderThanDays A String representation of the number of days that the document should be older than.
     *                             Must be convertible to an Integer.
     *                              - If it's '0', the method deletes all flagged documents regardless of their date.
     *                              - If a positive number is given, only documents that were flagged this many days ago or more are deleted.
     * @param nMaxDeletesPerDatabase A String representation of the maximum number of documents to delete per database.
     *                                Must be convertible to an Integer. Defines the upper limit of documents to delete per single database.
     * @return A String message stating the total number of deleted documents across all databases.
     * @throws ClassCastException  If the parameters nOlderThanDays or nMaxDeletesPerDatabase are not convertible to an Integer.
     * @throws NullPointerException If an attempt is made to delete a document from a non-existent database.
     */
    @Override
    def DeleteAllMarkedDocuments(String nOlderThanDays, String nMaxDeletesPerDatabase) {

        List<Tenant> tenantList = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e')
                .list()

        def countAll = 0

        tenantList.each {Tenant tenant ->

            List<Database> databaseList = dataManager.load(Database.class)
                    .query("select e from wfmarchive_Database e where e.tenantId=:tenant")
                    .parameter("tenant", tenant.tenantId)
                    .view("database-view")
                    .list()

            def count = 0

            databaseList.each {Database database ->

                try {

                    log.info("Starting to actually delete documents marked for deletion for the database ${database.name}")

                    MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name) as MongoDatabase

                    count = 0


                    if (mongoDatabase) {
                        MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")
                        Integer parsedNBatch = nMaxDeletesPerDatabase.toInteger()
                        MongoCursor<Document> iterator = fsFilesCollection.find(eq(MongoServiceBean.DELETEDFIELD, true)).limit(parsedNBatch).iterator()
                        while (iterator.hasNext()) {
                            Document doc = iterator.next()
                            try {
                                Date deletedDate = doc.getDate(MongoServiceBean.DELETEDDATE)
                                if (nOlderThanDays.toInteger() == 0) {
                                    archiveService.DeleteDocument(mongoDatabase, doc.getObjectId("_id"))
                                    count = count + 1
                                    countAll = countAll + 1
                                } else if (deletedDate) {
                                    use(TimeCategory) {
                                        Date thresholdDate = new Date() - nOlderThanDays.toInteger().days
                                        if (deletedDate.before(thresholdDate)) {
                                            archiveService.DeleteDocument(mongoDatabase, doc.getObjectId("_id"))
                                            count = count + 1
                                            countAll = countAll + 1
                                        } else {
                                            log.info("Document ${doc.getObjectId("_id")} marked for deletion, is not older than ${nOlderThanDays} days")
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                log.error("An error occurred while processing the document ${doc.getObjectId("_id")}", e)
                            }
                        }
                    }

                } catch (Exception e) {
                    log.error("An error has occurred while deleting documents in the database ${database.name}", e)
                }

            }

        }

        return "Finished deleting  ${countAll.toString()} documents"
    }


/**
 * This method manages the document deletion policies for various document types across the system.
 * It is run periodically to identify and mark documents for deletion according to the predefined rules set for each document type.
 *
 * The process is as follows:
 * For each tenant, it retrieves all databases and for each database, the document types with enabled 'deleteolddocs' flag are retrieved.
 * For each document type, the 'deleteaftermonths' attribute is used to calculate the date before which documents should be marked for deletion.
 * All documents of the pertinent type older than the calculated date are then marked for deletion.
 *
 * @return String A message indicating the completion of the operation along with the total number of documents marked for deletion across all tenants and databases.
 */
    @Override
    def MarkDocumentsForDeletionFromDocumentType() {

        def message = ""

        Transaction tx = persistence.createTransaction()

        try {

            // Forbindelse til CUBA
            em = persistence.getEntityManager()

            List<Tenant> tenantList = dataManager.load(Tenant.class)
                    .query('select e from cubasdbmt$Tenant e')
                    .list()

            def countAll = 0

            tenantList.each {Tenant tenant ->

                List<Database> databaseList = dataManager.load(Database.class)
                        .query("select e from wfmarchive_Database e where e.tenantId=:tenant")
                        .parameter("tenant", tenant.tenantId)
                        .view("database-view")
                        .list()


                databaseList.each {Database database ->

                    def count = 0

                    MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name) as MongoDatabase

                    // Retrieve a list of document types that are defined to use an auto deletion policy
                    List<DocumentType> documentTypeList = dataManager.load(DocumentType.class)
                            .query("select e from wfmarchive_DocumentType e where e.tenantId=:tenant and e.database=:database and e.deleteolddocs=true and e.deletemethod=:deletemethod")
                            .parameter("tenant", tenant.tenantId)
                            .parameter("database", database)
                            .parameter("deletemethod", DeletionMethodEnum.DIRECTLY)
                            .view("documentType-view")
                            .list()


                    /**
                     * This section of code iterates over each `documentType` instance present within the `documentTypeList`.
                     * For each `documentType`, a calculation is performed to determine the date before which documents of this type should be deleted.
                     * This delete-before-date is calculated based on the current date (`LocalDate.now()`) and the number of months specified in the `documentType.deleteaftermonths` attribute.
                     * The calculated date is the first day of the specified number of months prior to the current date.*/
                    documentTypeList.each {DocumentType documentType ->

                        LocalDate deleteBefore = archiveService.calculatedCutOffDate(documentType.deleteaftermonths.toLong())

                        // Retrieve a list of documents of the current `documentType` that are older than the calculated delete-before-date
                        log.info("Starting to mark documents of type ${documentType.name} for deletion in the database ${database.name} - Older than ${deleteBefore}")

                        MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                        // Retrieve a list of documents of the current `documentType` that are older than the calculated delete-before-date
                        // and that have not already been marked for deletion
                        Bson filter = and(eq(MongoServiceBean.DOCUMENTTYPE, documentType.name),
                                lt(MongoServiceBean.SORTDATE, deleteBefore),
                                ne(MongoServiceBean.DELETEDFIELD, true));

                        // Mark the retrieved documents for deletion
                        Bson updateOperation = Updates.combine(Updates.set(MongoServiceBean.DELETEDFIELD, true),
                                Updates.set(MongoServiceBean.DELETEDDATE, LocalDateTime.now()),
                                Updates.set(MongoServiceBean.DELETEDBY, "Agent"))

                        UpdateResult result = fsFilesCollection.updateMany(filter, updateOperation);
                        def markedDocuments = result.getModifiedCount()

                        log.info("${markedDocuments} documents marked for deletion in the database ${database.name} with documenttype ${documentType.name}")

                        if (markedDocuments >= 0) {
                            DeletionLog deletionLog = metadata.create(DeletionLog.class)
                            deletionLog.tenantId = tenant.tenantId
                            deletionLog.database = database
                            deletionLog.documentType = documentType
                            // deletionLog.deletionMethod = DeletionMethodEnum.DIRECTLY
                            deletionLog.month = documentType.deleteaftermonths
                            deletionLog.deleteBefore = deleteBefore
                            deletionLog.count = (Integer) markedDocuments
                            em.persist(deletionLog)
                        }

                        count = count + result.getModifiedCount()


                    }

                    log.info("Finished marking ${count.toString()} documents for deletion in the database ${database.name}")
                    countAll = countAll + count

                }

            }

            message = "Finished marking deletion of ${countAll.toString()} documents"


        } catch (Exception e) {
            log.error("An error has occurred while marking documents for deletion", e)
            message = "An error has occurred while marking documents for deletion: ${e.message}"
        }

        finally {

            tx.commit()
            tx.end()

        }


        return message

    }

/**
 * This method is used to extract metadata and populate it into an internal table in the database.
 * It follows several steps such as cleanup, fetching necessary details, iterating through tenants,
 * databases, document types, and the documents themselves.
 *
 * @return A message confirming completion of the extraction process or an error message in case of a failure.
 * @throws Exception if any error occurs while extracting and storing the documents.
 */
    @Override
    def ExtractMetadataToInternalTable() {
        def message = ""
        Transaction tx = null

        try {
            tx = persistence.createTransaction()
            em = persistence.getEntityManager()

            // Delete all documents from the internal table
            em.createQuery("delete from wfmarchive_DocumentsForDeletion e").executeUpdate()

            List<Tenant> tenantList = fetchTenants()
            def countAll = 0

            tenantList.each {Tenant tenant ->

                def databaseList = fetchDatabasesByTenant(tenant)

                databaseList.each {Database database ->

                    def count = 0

                    MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name) as MongoDatabase
                    def documentTypeList = fetchDocumentTypesWithDeletionMethod(tenant, database, DeletionMethodEnum.INTERNALTABLE as String)

                    documentTypeList.each {DocumentType documentType ->

                        log.info("Starting to extract documents of type ${documentType.name} for inspection in the database ${database.name}")

                        LocalDate deleteBefore = archiveService.calculatedCutOffDate(documentType.deleteaftermonths.toLong())
                        MongoCursor cursor = fetchMongoDocumentsBeforeCutOffDate(documentType, mongoDatabase, deleteBefore)

                        try {

                            cursor.each() {Document doc ->
                                copyMongoDocumentToInternalTable(em, doc, tenant, database, documentType)
                                count = count + 1
                                countAll = countAll + 1
                            }

                            if (count > 0) {
                                createDeletionLog(em, tenant.tenantId, database, "Extract to Internal", documentType, DeletionMethodEnum.INTERNALTABLE, deleteBefore, count)
                            }

                        } finally {
                            cursor.close()
                        }

                    }

                    log.info("Finished extracting ${count.toString()} documents for inspection in the database ${database.name}")
                    countAll = countAll + count
                }
            }

            message = "Finished extracting ${countAll.toString()} documents for inspection"
            tx.commit()

        } catch (Exception e) {
            // tx.rollback()
            log.error("An error has occurred while extracting documents for inspection", e)
            message = "An error has occurred while extracting documents for inspection: ${e.message}"
        } finally {

            tx.end()

        }

        return message
    }

    /**
     * This method deletes documents using the internal table.
     *
     * It first obtains a list of tenants and for each tenant, it fetches the databases linked to the tenant.
     * Then for each database, it fishes out the documents that are marked for deletion (deletionType = DELETE).
     *
     * The documents obtained are sorted by tenantId, database and documentType.
     *
     * When the document type changes, it logs the count and starts a new one.
     * It also fetches the document type and creates a deletion log.
     *
     * Thereafter, it deletes each document and counts the number of documents deleted.
     * This is done by calling the archiveService.DeleteDocument() method.
     * After deleting, the document's deletionType is updated to ISDELETED (doc.deletionType = DeletionTypeEnum.ISDELETED).
     *
     * After the execution of the transaction, it returns a String showing the number of documents deleted using the internal table.
     *
     * Exception handling is put in place to handle any exceptions that may occur during the process
     * with an error message: "An error has occurred while deleting documents".
     *
     * @return A string detailing the number of documents deleted.
     *
     * @throws Exception if any error occurs during the deletion process.
     */

    @Override
    def MarkDocumentsUsingInternalTable() {

        int countAll = 0

        Transaction tx = null
        try {
            tx = persistence.createTransaction()
            em = persistence.getEntityManager()

            // Fetching all tenantIds
            List<Tenant> tenants = fetchTenants()

            tenants.each {Tenant tenant ->
                // Fetching databases for current tenant
                List<Database> databases = fetchDatabasesByTenant(tenant)

                databases.each {Database database ->
                    // For each tenantId and database get the documents. The documents are sorted by tenantId, database and documentType
                    List<DocumentsForDeletion> documents = dataManager.load(DocumentsForDeletion.class)
                            .query("select e from wfmarchive_DocumentsForDeletion e where e.deletionType=:deletionType and e.tenantId=:tenantId and e.database=:database order by e.tenantId, e.database, e.documentType")
                            .parameter("deletionType", DeletionTypeEnum.DELETE)
                            .parameter("tenantId", tenant.tenantId)
                            .parameter("database", database)
                            .list()

                    // Delete each document and count
                    String currentType = ''
                    int typeCount = 0
                    documents.each {DocumentsForDeletion doc ->

                        // If the document type changes, log out the count and start a new one
                        if (doc.documentType != currentType) {
                            if (currentType != '') {

                                // Fetch the document type
                                //  DocumentType docType = fetchDocumentType(tenant.tenantId, database, currentType)
                                //  createDeletionLog(em, doc.tenantId, doc.database, "Mark docs in Mongo", docType, DeletionMethodEnum.INTERNALTABLE, null, typeCount)
                            }

                            currentType = doc.documentType
                            typeCount = 0
                        }

                        archiveService.DeleteDocument(doc.database.name, doc.documentId)
                        doc.deletionType = DeletionTypeEnum.ISDELETED
                        em.merge(doc)

                        typeCount++
                        countAll++
                    }

                }
            }

            tx.commit()
        } catch (Exception e) {
            log.error("An error has occurred while deleting documents", e)
        } finally {
            if (tx != null) tx.end()
        }

        return "Documents deleted using internal table: ${countAll.toString()}"
    }

/**
 * Extracts metadata to DB2 table.
 *
 * <p>This method extracts metadata from a specified tenant's database and stores it in a DB2 table.
 * This process involves a transactional operation, which includes deletion of all documents from the internal table,
 * extraction of documents of specific types for inspection from the database and eventual logging of their deletion.
 * This operation is executed per each database of every tenant linked with the system.</p>
 *
 * @param tenantId The ID of the tenant whose database is to be accessed. Non-null.
 * @param databaseName The name of the database to extract metadata from. Non-null.
 *
 * @return A string message indicating the outcome of the extraction process. This includes the total count
 *         of documents extracted for inspection, or an indication of an error that occurred during the extraction process.
 * @throws RuntimeException if the DB2 library has not been specified for the tenant's database.
 */
    @Override
    def ExtractMetadataToDB2Table(String tenantId, String databaseName, String documentLimit = 100000) {
        // Set a default limit
        def message = ""
        def ndocumentLimit = documentLimit.toInteger()
        Transaction tx = null
        Connection conn = null

        try {
            tx = persistence.createTransaction()
            em = persistence.getEntityManager()

            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            Database thisDatabase = databaseService.getDatabase(tenantId, databaseName)

            if (!thisDatabase.getIseriesLibrary()) {
                throw new RuntimeException("The DB2 library has not been specified for tenant ${tenantId}, database ${databaseName}")
            }

            // Delete all documents from the external DB2 table
            sql.execute('DELETE FROM ' + thisDatabase.getIseriesLibrary().trim() + '.' + DB2DELETETABLE)

            def count = 0
            def reachedLimit = false  // Flag to check if document limit is reached

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(thisDatabase.name) as MongoDatabase
            def documentTypeList = fetchDocumentTypesWithDeletionMethod(tenantId, thisDatabase, DeletionMethodEnum.DB2TABLE.getId())

            documentTypeList.each {DocumentType documentType ->
                if (reachedLimit) return  // Exit the loop early if limit is reached

                log.info("Starting to extract documents of type ${documentType.name} for inspection in the database ${databaseName}")

                LocalDate deleteBefore = archiveService.calculatedCutOffDate(documentType.deleteaftermonths.toLong())
                log.info("Extract documents before ${deleteBefore}")
                MongoCursor<Document> cursor = fetchMongoDocumentsBeforeCutOffDate(documentType, mongoDatabase, deleteBefore)

                String insertQuery = 'INSERT INTO ' + thisDatabase.getIseriesLibrary().trim() + '.' + DB2DELETETABLE + ' (TENID,ARCHIVE,DOCTYP,DOCID,JSON,SORDAT,STATUS) VALUES(?,?,?,?,?,?,?)'

                conn.setAutoCommit(false) // Turn off auto-commit for batch execution

                PreparedStatement stmt = conn.prepareStatement(insertQuery.toString())

                try {
                    cursor.forEachRemaining {Document doc ->
                        if (count >= ndocumentLimit) {
                            reachedLimit = true  // Set the flag to indicate the limit has been reached
                            log.info("Document limit of ${documentLimit} reached, stopping extraction.")
                            // Log the limit reached
                            return  // Exit the current iteration
                        }

                        copyMongoDocumentToDB2Table(stmt, doc, tenantId, thisDatabase, documentType)
                        count++

                        if (count % 1000 == 0) { // Execute batch every 1000 inserts
                            log.info("Batch insert of 1000 documents")
                            stmt.executeBatch() // Execute batch
                            conn.commit() // Commit transaction
                        }
                    }

                    if (count > 0) {
                        createDeletionLog(em, tenantId, thisDatabase, "Mark docs in MongoDb", documentType, DeletionMethodEnum.DB2TABLE, deleteBefore, count)
                    }

                    stmt.executeBatch() // Execute any remaining inserts in the batch
                    conn.commit() // Commit transaction

                } finally {
                    log.info("Batch insert of the final documents")
                    conn.setAutoCommit(true) // Turn auto-commit back on
                    if (cursor != null) cursor.close()
                    if (stmt != null) stmt.close()
                }
            }

            tx.commit()
            message = "Finished extracting ${count} documents for inspection in the database ${databaseName}"
            log.info("Finished extracting ${count} documents for inspection in the database ${databaseName}")

        } catch (Exception e) {
            log.error("An error has occurred while extracting documents for inspection", e)
            message = "An error has occurred while extracting documents for inspection: ${e.message}"
            if (tx != null) tx.end()
        } finally {
            if (tx != null) tx.end()
            if (conn != null) conn.close()
        }

        return message
    }


    /**
     * This method copies a MongoDB document into an internal table for further processing.
     *
     * @param em EntityManager to aid in persisting the deta to the database.
     * @param doc Document to be copied from MongoDB.
     * @param tenant The Tenant object related to this operation.
     * @param database The Database object where the table is present.
     * @param documentType The type of the MongoDB Document.
     *
     * It extracts metadata from the document and sets properties for an instance of
     * the DocumentsForDeletion class. If the "sortdate" in the doc is a string,
     * it converts it to a LocalDate object using the specified pattern. If it is not a string,
     * it is assumed to be a metadata date which is converted to a LocalDate object.
     * The method then sets the DeletionTypeEnum to UNPROCESSED, and saves the
     * DocumentsForDeletion object in the database.
     *
     * Note: The method does not return any result, the result of this operation
     * is the persisted DocumentsForDeletion object in the database.
     */
    private def copyMongoDocumentToInternalTable(EntityManager em, Document doc, Tenant tenant, Database database, DocumentType documentType) {

        LocalDate sortdate
        Instant instant;

        Document metaData = (Document) doc.get("metadata");

        // Custom JSON writer settings to format dates
        JsonWriterSettings jsonWriterSettings = JsonWriterSettings.builder()
                .dateTimeConverter(new Converter<Long>() {
                    @Override
                    void convert(Long value, StrictJsonWriter writer) {
                        // Convert the epoch millis to the required date format
                        LocalDate localDate = Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault()).toLocalDate()
                        writer.writeString(localDate.format(DateTimeFormatter.ofPattern("yyyyMMdd")))
                    }
                })
                .build()

        DocumentsForDeletion documentsForDeletion = metadata.create(DocumentsForDeletion.class)
        documentsForDeletion.tenantId = tenant.tenantId
        documentsForDeletion.database = database
        documentsForDeletion.documentType = documentType.name
        documentsForDeletion.documentId = doc.getObjectId("_id").toString()
        documentsForDeletion.metaData = metaData.toJson(jsonWriterSettings)

        Object tmpdate = doc.get("sortdate");
        if (tmpdate instanceof String) {
            sortdate = LocalDate.parse(tmpdate.toString(), DateTimeFormatter.ofPattern("yyyyMMdd"));
        } else {
            instant = metaData.getDate("sortdate").toInstant();
            ZonedDateTime zonedDateTime = instant.atZone(ZoneId.systemDefault());
            sortdate = zonedDateTime.toLocalDate();
        }

        documentsForDeletion.sortDate = sortdate
        documentsForDeletion.deletionType = DeletionTypeEnum.UNPROCESSED
        em.persist(documentsForDeletion)
    }


    @Override
    def MarkDocumentsUsingDB2Table(String tenantId, String databaseName) {
        Connection conn = null
        try {
            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)
            processDocuments(tenantId, databaseName, sql, Integer.MAX_VALUE)
            // Integer.MAX_VALUE to indicate no limit
        } catch (Exception e) {
            log.error("An error has occurred while deleting documents", e)
        } finally {
            if (conn != null) conn.close()
        }
        return "Documents marked for deletion using DB2 table"
    }

    @Override
    def MarkDocumentsUsingDB2Table(String tenantId, String databaseName, String maxDocuments) {
        Connection conn = null
        try {
            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)
            processDocuments(tenantId, databaseName, sql, maxDocuments.toInteger())
        } catch (Exception e) {
            log.error("An error has occurred while deleting documents", e)
        } finally {
            if (conn != null) conn.close()
        }
        return "Documents marked for deletion using DB2 table"
    }

    private void processDocuments(String tenantId, String databaseName, Sql sql, int maxDocuments) {
        int countAll = 0
        int processedDocuments = 0
        Transaction tx = null
        try {
            tx = persistence.createTransaction()
            em = persistence.getEntityManager()
            Database thisDatabase = databaseService.getDatabase(tenantId, databaseName)
            String currentType = ''
            int typeCount = 0
            def sqlSelect = "SELECT * FROM ${thisDatabase.getIseriesLibrary()}.${DB2DELETETABLE} WHERE STATUS=${DeletionTypeEnum.DELETE.getId()} ORDER BY TENID,ARCHIVE,DOCTYP"

            sql.eachRow(sqlSelect.toString(), {row ->
                if (maxDocuments > 0 && processedDocuments >= maxDocuments) {
                    return // exit iteration
                }

                def doctyp = row.getString("DOCTYP")
                if (doctyp != currentType) {
                    if (currentType != '') {
                        // TODO - Fjernet dette, da det ofte fejler og er ret meget nice to have
                        // DocumentType docType = fetchDocumentType(tenantId, thisDatabase, currentType)
                        // createDeletionLog(em, tenantId, thisDatabase, "Mark docs in MongoDb", docType, DeletionMethodEnum.DB2TABLE, null, typeCount)
                        // tx.commit()
                    }
                    currentType = doctyp
                    typeCount = 0
                }

                def docid = row.getString("DOCID")
                def executeSQLUpdate = ""
                if (archiveService.MarkDeleteDocument(thisDatabase.name, docid)) {
                    executeSQLUpdate = "UPDATE ${thisDatabase.getIseriesLibrary()}.${DB2DELETETABLE} SET STATUS=${DeletionTypeEnum.ISDELETED.getId()} WHERE DOCID='${docid}'"
                } else {
                    executeSQLUpdate = "UPDATE ${thisDatabase.getIseriesLibrary()}.${DB2DELETETABLE} SET STATUS=${DeletionTypeEnum.ERROR.getId()} WHERE DOCID='${docid}'"
                }

                sql.executeUpdate(executeSQLUpdate.toString())
                typeCount++
                countAll++
                processedDocuments++
            })
            tx.commit()
        } catch (Exception e) {
            log.error("An error has occurred while deleting documents", e)
        } finally {
            if (tx != null) tx.end()
        }
        log.info("Documents marked for deletion using DB2 table: ${countAll.toString()}")
    }

/**
 * This method is used to create a deletion log entry for a document using the specified parameters.
 *
 * @param em The EntityManager used for database interactions.
 * @param tenant An instance of Tenant, providing details about the tenant.
 * @param database An instance of Database, providing details about the database.
 * @param documentType An instance of DocumentType, specifying the type of the document.
 * @param deleteBefore A threshold date, indicating documents older than this date should be deleted.
 * @param markedDocuments The number of documents marked for deletion.
 * @return No return value (the method is over type 'def', which in Groovy is typically void).
 *
 * @see DeletionLog* @see Tenant* @see Database* @see DocumentType
 */
    private def createDeletionLog(EntityManager em, String tenantId, Database database, String action, DocumentType documentType, DeletionMethodEnum deletionMethod, LocalDate deleteBefore, Long markedDocuments) {
        DeletionLog deletionLog = metadata.create(DeletionLog.class)
        deletionLog.tenantId = tenantId
        deletionLog.database = database
        deletionLog.documentType = documentType
        deletionLog.deletionMethod = deletionMethod
        deletionLog.month = documentType.deleteaftermonths
        deletionLog.deleteBefore = deleteBefore
        deletionLog.count = (Integer) markedDocuments
        em.persist(deletionLog)
    }


/**
 * Copies given MongoDB document to a DB2 table.
 *
 * @param statement The SQL object to execute the insert operation.
 * @param doc The Document object to be copied.
 * @param tenant The Tenant object contains information related to the tenant.
 * @param database The Database object contains information related to the database.
 * @param documentType The DocumentType object contains information related to the type of the document.
 *
 * This method assumes that the doc parameter has "metadata" and "sortdate" fields.
 * Also assert that the date in the "sortdate" field can be in a string format or an instance of a meta Date class.
 * In the case of a string it should be in "yyyyMMdd" format.
 * The dateFormat of "sortdate" is used in two ways -
 * 1.If it is a String, it is parsed as a LocalDate using DateTimeFormatter.ofPattern("yyyyMMdd").
 * 2.If it is an Instant, it is converted into a ZonedDateTime and then converted to a LocalDate.
 *
 * The method then sets these values in a params map and inserts them into a DB2 database using the sql.executeInsert method.
 *
 * Note: The database name is retrieved from the given Tenant object and is added to each document being copied.
 */
    private static def copyMongoDocumentToDB2Table(PreparedStatement statement, Document doc, String tenantId, Database database, DocumentType documentType) {

        LocalDate sortdate
        Instant instant
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd")

        Document metaData = (Document) doc.get("metadata")

        Object tmpdate = doc.get("sortdate")
        if (tmpdate instanceof String) {
            sortdate = LocalDate.parse(tmpdate.toString(), formatter)
        } else {
            instant = metaData.getDate("sortdate").toInstant()
            ZonedDateTime zonedDateTime = instant.atZone(ZoneId.systemDefault())
            sortdate = zonedDateTime.toLocalDate()
        }

        // Custom JSON writer settings to format dates
        JsonWriterSettings jsonWriterSettings = JsonWriterSettings.builder()
                .dateTimeConverter(new Converter<Long>() {
                    @Override
                    void convert(Long value, StrictJsonWriter writer) {
                        // Convert the epoch millis to the required date format
                        LocalDate localDate = Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault()).toLocalDate()
                        writer.writeString(localDate.format(formatter))
                    }
                })
                .build()

        statement.setString(1, tenantId.take(20))
        statement.setString(2, database.name.take(20))
        statement.setString(3, documentType.name.take(50))
        statement.setString(4, doc.getObjectId("_id").toString().take(24))
        statement.setString(5, metaData.toJson(jsonWriterSettings).take(1000))
        statement.setString(6, formatter.format(sortdate).take(8))
        statement.setInt(7, DeletionTypeEnum.UNPROCESSED.getId().toInteger())

        statement.addBatch()
    }


/**
 * This method fetches documents of a particular type from a MongoDB collection
 * that were created before a specified cut-off date,
 * and that have not been marked as deleted.
 *
 * @param documentType the type of the documents to fetch
 * @param mongoDatabase the MongoDB database from which to fetch the documents
 * @param deleteBefore the cut-off date; documents created after this date are not fetched
 *
 * @return a cursor to iterate over the fetched documents
 *
 */
    private static def fetchMongoDocumentsBeforeCutOffDate(DocumentType documentType, MongoDatabase mongoDatabase, LocalDate deleteBefore) {
        MongoCollection<Document> fsFilesCollection = mongoDatabase.getCollection("fs.files")

        Bson filter = and(
                eq(MongoServiceBean.DOCUMENTTYPE, documentType.name),
                lt(MongoServiceBean.SORTDATE, deleteBefore),
                ne(MongoServiceBean.DELETEDFIELD, true)
        )

        FindIterable<Document> documents = fsFilesCollection.find(filter)
        MongoCursor<Document> cursor = documents.iterator()
        return cursor
    }

/**
 * This method fetches the list of all tenants from the database.
 * The method loads the Tenant.class from the data manager, and queries for all Tenant entities.
 *
 * @return List<Tenant> - Returns a list of Tenant objects that represents all the tenants found in the database.
 */
    private def fetchTenants() {
        List<Tenant> tenantList = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e')
                .list()
        return tenantList
    }

/**
 * Fetches and returns a list of databases associated with a specific tenant.
 *
 * @param tenant The Tenant object for which databases need to be fetched.
 * @return A list of Database objects associated with the tenant. Returns an empty list if no database is found.
 *
 * @throws IllegalStateException if the tenant is not found in the current context.
 *
 * The method executes a JPQL query that selects all databases from the 'wfmarchive_Database' entity
 * where the 'tenantId' field matches the 'tenantId' of the provided tenant. It uses the 'database-view'
 * view to limit the number of fields that are fetched from the database.
 *
 * @see Database* @see Tenant
 */
    private def fetchDatabasesByTenant(Tenant tenant) {
        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId=:tenant")
                .parameter("tenant", tenant.tenantId)
                .view("database-view")
                .list()
        return databaseList
    }

/**
 * Fetches the list of Document Types with a specific deletion method.
 * This method retrieves all Document Types that have their 'deleteolddocs'
 * property set to true and their 'deletemethod' property matching the provided deletion method.
 *
 * @param tenant The tenant entity from which document types are to be fetched.
 * @param database The database entity where the document types are stored.
 * @param deletionMethod The specific deletion method criteria for the document types to be fetched.
 * @return List<DocumentType> Returns a list of Document Types that match the provided tenant, database, and deletion method.
 */
    private def fetchDocumentTypesWithDeletionMethod(Tenant tenant, Database database, String deletionMethod) {
        List<DocumentType> documentTypeList = dataManager.load(DocumentType.class)
                .query("select e from wfmarchive_DocumentType e where e.tenantId=:tenant and e.database=:database and e.deleteolddocs=true and e.deletemethod=:deletemethod")
                .parameter("tenant", tenant.tenantId)
                .parameter("database", database)
                .parameter("deletemethod", deletionMethod)
                .view("documentType-view")
                .list()
        return documentTypeList
    }

/**
 * Fetches list of document types with specified deletion method.
 *
 * @param tenantId The tenant identifier.
 * @param database The database instance.
 * @param deletionMethod The document deletion method.
 *
 * @return List of document types.
 *
 * This method uses a query to extract all document types for a given tenant, database, and deletion method.
 * The document types must also match the deletion value of true. It then returns the list of these document types.
 */
    private def fetchDocumentTypesWithDeletionMethod(String tenantId, Database database, String deletionMethod) {
        List<DocumentType> documentTypeList = dataManager.load(DocumentType.class)
                .query("select e from wfmarchive_DocumentType e where e.tenantId=:tenant and e.database=:database and e.deleteolddocs=true and e.deletemethod=:deletemethod")
                .parameter("tenant", tenantId)
                .parameter("database", database)
                .parameter("deletemethod", deletionMethod)
                .view("documentType-view")
                .list()
        return documentTypeList
    }

/**
 * Fetches a DocumentType object by its tenantId, database, and name.
 *
 * @param tenantId the identifier of the tenant
 * @param database the database in which the DocumentType is stored
 * @param documentType the name of the DocumentType
 *
 * @return the fetched DocumentType object
 * @throws IllegalStateException if there is no matching DocumentType found
 */
    private def fetchDocumentType(String tenantId, Database database, String documentType) {
        DocumentType docType = dataManager.load(DocumentType.class)
                .query("select e from wfmarchive_DocumentType e where e.tenantId=:tenant and e.database=:database and e.name=:documentType")
                .parameter("tenant", tenantId)
                .parameter("database", database)
                .parameter("documentType", documentType)
                .view("documentType-view")
                .one()
        return docType
    }

}
