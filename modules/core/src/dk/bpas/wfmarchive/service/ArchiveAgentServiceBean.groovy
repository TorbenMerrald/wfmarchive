package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.mongodb.BasicDBObject
import com.mongodb.client.FindIterable
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import com.mongodb.client.model.Updates
import com.mongodb.client.result.UpdateResult
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DeletionLog
import dk.bpas.wfmarchive.entity.DeletionMethodEnum
import dk.bpas.wfmarchive.entity.DeletionTypeEnum
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.DocumentsForDeletion
import groovy.util.logging.Slf4j
import org.bson.Document
import org.bson.conversions.Bson
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

import static com.mongodb.client.model.Filters.*

@Slf4j
@Service(ArchiveAgentService.NAME)
public class ArchiveAgentServiceBean implements ArchiveAgentService {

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


    def RecalculateAllFolders(String tenant, String databaseName) {

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId=:tenant and e.name=:db")
                .parameter("tenant", tenant)
                .parameter("db", databaseName)
                .view("database-view")
                .list()

        def count = 0
        def countAll = 0


        databaseList.each {Database database ->

            log.info("Starting to recalculate all folders for the database ${database.name}")

            Transaction tx = persistence.createTransaction()
            EntityManager em = persistence.getEntityManager()

            Query query = em.createQuery("delete from wfmarchive_FolderKeys e where e.tenantId=:tenant and e.database = :db")
            query.setParameter("db", database)
            query.executeUpdate()

            tx.commit()

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name) as MongoDatabase

            count = 0

            if (mongoDatabase) {

                MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                //     def today = LocalDateTime.now()
                //     def documentsWithOldFolderStructure = today.minus(2, ChronoUnit.DAYS)
                //     fsFilesCollection.updateMany(lt("updateFolderTimeStamp", documentsWithOldFolderStructure), set("updateFolderTimeStamp", today))

                def nCount = fsFilesCollection.count()
                def nStart = 0
                def nBatch = 1000

                while (nStart <= nCount) {

                    //       MongoCursor<Document> iterator = fsFilesCollection.find(gte("updateFolderTimeStamp", today)).sort(new BasicDBObject("uploadDate", -1)).skip(nStart).limit(nBatch).iterator()
                    MongoCursor<Document> iterator = fsFilesCollection.find().sort(new BasicDBObject("uploadDate", -1)).skip(nStart).limit(nBatch).iterator()

                    while (iterator.hasNext()) {

                        Document doc = iterator.next()
                        Document metaData = (Document) doc.get("metadata")
                        log.info(metaData.getString("documentType"))

                        archiveService.UpdateFolder(tenant, databaseName, metaData.getString("documentType"), fsFilesCollection, doc.getObjectId("_id"))
                        log.info("Folders updated")

                        count = count + 1
                        countAll = countAll + 1

                    }

                    nStart = nStart + nBatch

                    log.info("Processed ${countAll} documents")

                }

            }

            log.info("Finished recalculating folders for ${count.toString()} documents in the database ${database.name}")

        }

        return "Finished recalculating ${countAll.toString()} documents"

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
                                LocalDateTime deletedDate = doc.getDate(MongoServiceBean.DELETEDDATE) as LocalDateTime

                                if (nOlderThanDays.toInteger() == 0) {
                                    archiveService.DeleteDocument(mongoDatabase, doc.getObjectId("_id"))
                                    count = count + 1
                                    countAll = countAll + 1
                                } else if (deletedDate && deletedDate.isBefore(LocalDateTime.now().minusDays(nOlderThanDays.toInteger()))) {
                                    archiveService.DeleteDocument(mongoDatabase, doc.getObjectId("_id"))
                                    count = count + 1
                                    countAll = countAll + 1
                                } else {
                                    log.info("Document ${doc.getObjectId("_id")} marked for deletion, is not older than ${nOlderThanDays} days")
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


    @Override
    def MarkDocumentsForDeletionUsingInternalTable() {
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
                                createDeletionLog(em, tenant, database, documentType, deleteBefore, count)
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

    def createDeletionLog(EntityManager em, Tenant tenant, Database database, DocumentType documentType, deleteBefore, Long markedDocuments) {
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

    def copyMongoDocumentToInternalTable(EntityManager em, Document doc, Tenant tenant, Database database, DocumentType documentType) {

        LocalDate sortdate
        Instant instant;

        Document metaData = (Document) doc.get("metadata");
        DocumentsForDeletion documentsForDeletion = metadata.create(DocumentsForDeletion.class)
        documentsForDeletion.tenantId = tenant.tenantId
        documentsForDeletion.database = database
        documentsForDeletion.documentType = documentType.name
        documentsForDeletion.documentId = doc.getObjectId("_id").toString()
        documentsForDeletion.metaData = metaData.toJson()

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

    def fetchMongoDocumentsBeforeCutOffDate(DocumentType documentType, MongoDatabase mongoDatabase, LocalDate deleteBefore) {


        MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

        Bson filter = and(eq(MongoServiceBean.DOCUMENTTYPE, documentType.name),
                lt(MongoServiceBean.SORTDATE, deleteBefore),
                ne(MongoServiceBean.DELETEDFIELD, true));

        FindIterable<Document> documents = fsFilesCollection.find(filter);
        MongoCursor<Document> cursor = documents.iterator();
        return cursor
    }

    def fetchTenants() {
        List<Tenant> tenantList = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e')
                .list()
        return tenantList
    }

    def fetchDatabasesByTenant(Tenant tenant) {
        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId=:tenant")
                .parameter("tenant", tenant.tenantId)
                .view("database-view")
                .list()
        return databaseList
    }

    def fetchDocumentTypesWithDeletionMethod(Tenant tenant, Database database, String deletionMethod) {
        List<DocumentType> documentTypeList = dataManager.load(DocumentType.class)
                .query("select e from wfmarchive_DocumentType e where e.tenantId=:tenant and e.database=:database and e.deleteolddocs=true and e.deletemethod=:deletemethod")
                .parameter("tenant", tenant.tenantId)
                .parameter("database", database)
                .parameter("deletemethod", DeletionMethodEnum.INTERNALTABLE)
                .view("documentType-view")
                .list()
        return documentTypeList
    }
}
