package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.mongodb.BasicDBObject
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import com.mongodb.client.model.Updates
import com.mongodb.client.result.UpdateResult
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DeletionLog
import dk.bpas.wfmarchive.entity.DeletionMethodEnum
import dk.bpas.wfmarchive.entity.DocumentType
import groovy.util.logging.Slf4j
import org.bson.Document
import org.bson.conversions.Bson
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.time.LocalDate
import java.time.LocalDateTime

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
     * Deletes all documents marked for deletion in the MongoDB that are older than a certain number of days,
     * and iterates over the documents in batches.
     *
     * @param nOlderThanDays The age of the documents to delete (in days) as a String.
     *                       Documents equal to or older than this number will be deleted.
     *                       If this parameter is "0", all documents marked for deletion will be deleted.
     *
     * @param nBatch The batch size for document deletion as a String.
     *               The number of documents to be processed per batch.
     *               Batching is used to avoid potential memory issues with large collections of documents.
     *
     * @return A string detailing the total number of documents deleted.
     */
    @Override
    def DeleteAllMarkedDocuments(String nOlderThanDays, String nBatch) {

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

                log.info("Starting to actually delete documents marked for deletion for the database ${database.name}")

                MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name) as MongoDatabase

                count = 0

                if (mongoDatabase) {

                    MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                    def nCount = fsFilesCollection.countDocuments()
                    Integer nStart = 0
                    Integer parsedNBatch = nBatch.toInteger()

                    while (nStart <= nCount) {

                        MongoCursor<Document> iterator = fsFilesCollection.find(eq(MongoServiceBean.DELETEDFIELD, true)).skip(nStart).limit(parsedNBatch).iterator()

                        while (iterator.hasNext()) {

                            Document doc = iterator.next()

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

                        }

                        nStart = nStart + parsedNBatch

                    }

                }

                log.info("Finished deleting ${count.toString()} documents in the database ${database.name}")

            }

        }

        return "Finished deleting ${countAll.toString()} documents"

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
                     * The calculated date is the first day of the specified number of months prior to the current date.
                     */
                    documentTypeList.each {DocumentType documentType ->

                        def deleteBefore = LocalDate.now().minusMonths(documentType.deleteaftermonths.toInteger() + 1).withDayOfMonth(1)

                        // Retrieve a list of documents of the current `documentType` that are older than the calculated delete-before-date
                        log.info("Starting to mark documents of type ${documentType.name} for deletion in the database ${database.name} - Older than ${deleteBefore}")

                        MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                        // Retrieve a list of documents of the current `documentType` that are older than the calculated delete-before-date
                        // and that have not already been marked for deletion
                        Bson filter = and(eq(MongoServiceBean.DOCUMENTTYPE, documentType.name),
                                lt(MongoServiceBean.SORTDATE, deleteBefore),
                                ne(MongoServiceBean.DELETEDFIELD, true));

                        // Mark the retrieved documents for deletion
                        Bson updateOperation = Updates.combine(
                                Updates.set(MongoServiceBean.DELETEDFIELD, true),
                                Updates.set(MongoServiceBean.DELETEDDATE, LocalDateTime.now()),
                                Updates.set(MongoServiceBean.DELETEDBY, "Agent")
                        )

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

            return "Finished marking deletion of ${countAll.toString()} documents"


        } finally {

            tx.commit()
            tx.end()

        }


    }
}