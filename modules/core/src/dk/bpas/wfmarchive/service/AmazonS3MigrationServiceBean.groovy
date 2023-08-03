package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import com.mongodb.client.gridfs.GridFSBucket
import com.mongodb.client.gridfs.GridFSBuckets
import com.mongodb.client.result.DeleteResult
import com.mongodb.client.result.UpdateResult
import dk.bpas.wfmarchive.config.AmazonS3Config
import dk.bpas.wfmarchive.entity.Database
import groovy.util.logging.Slf4j
import org.bson.Document
import org.bson.types.ObjectId
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.nio.charset.StandardCharsets

import static com.mongodb.client.model.Filters.eq
import static com.mongodb.client.model.Filters.exists
import static com.mongodb.client.model.Updates.set

@Slf4j
@Service(AmazonS3MigrationService.NAME)
public class AmazonS3MigrationServiceBean implements AmazonS3MigrationService {

    /**
     * Migrate archived files from iSeries
     * @param tenant - Like "default"
     * @param databaseName - Like "Invoice"
     * @param nDocs - Like "1000"
     * @param isDemo - Set to TRUE if demo attachments should be used instead of the original file
     */
    @Inject
    MongoService mongoService
    @Inject
    AmazonS3Service amazonS3Service
    @Inject
    AmazonS3Config amazonS3Config
    @Inject
    DatabaseService databaseService
    @Inject
    DataManager dataManager

    @Override
    def Exec(String tenant, String databaseName, String nDocs) {

        if (!tenant) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant")
        }

        Database thisDatabase = databaseService.getDatabase(tenant, databaseName)

        if (thisDatabase.isS3enabled) {

            log.info("Migrating tenant: ${tenant}, database: ${databaseName}, nDocs: ${nDocs}")
            def message = MigrateDocumentsToAmazonS3(tenant, databaseName, nDocs)
            log.info("Finished migrating tenant: ${tenant}, database: ${databaseName}")
            return message

        } else {
            return "S3 is not enabled for this database - migration is not possible"
        }

    }


    private def MigrateDocumentsToAmazonS3(String tenant, String databaseName, String nDocs) {

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId = :tenant and e.name=:db")
                .parameter("tenant", tenant)
                .parameter("db", databaseName)
                .view("database-view")
                .list()

        def count = 0
        def countAll = 0

        databaseList.each {Database database ->

            log.info("Starting to migrate documents to S3 for the tenant <${tenant}> database <${database.name}>")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name) as MongoDatabase

            count = 0

            if (mongoDatabase) {

                MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                MongoCursor<Document> iterator = fsFilesCollection.find(exists("metadata.S3_key", false)).iterator()

                while (iterator.hasNext()) {

                    Document doc = iterator.next()

                    try {

                        Document metaData = (Document) doc.get("metadata")

                        if (metaData) {

                            Object fileId = doc.getObjectId("_id")

                            String fileName = doc.getString("filename")
                            String contentType = doc.getString("contentType")
                            long length = doc.getLong("length")

                            GridFSBucket gridFSBucket = GridFSBuckets.create(mongoDatabase)

                            gridFSBucket.openDownloadStream(new ObjectId(fileId.toString())).withCloseable {fileInputStream ->

                                // Now store the correct file in S3, using the present bucket and calculated key
                                def s3_bucket = amazonS3Config.getS3Bucketname()
                                // Replace certain chars with underscores, as S3 does not allow them. Then URL encode the filename
                                def s3_key = "${tenant}/${databaseName}/${fileId.toString()}_${sanitizeForS3(fileName)}".toString()

                                log.debug("Ready to uploading the file to S3 - bucket: ${s3_bucket} key: ${s3_key}")
                                amazonS3Service.saveFile(s3_bucket, s3_key, contentType, fileInputStream, length)
                                log.debug("Finished uploading the file to S3 - bucket: ${s3_bucket} key: ${s3_key}")

                                metaData.put("S3_enabled", "1")
                                metaData.put("S3_bucket", s3_bucket)
                                metaData.put("S3_key", s3_key)

                                // Update the metadata in the database
                                UpdateResult result = fsFilesCollection.updateOne(eq("_id", fileId), set("metadata", metaData));
                                log.debug("Matched documents: " + result.getMatchedCount());
                                log.debug("Documents updated: " + result.getModifiedCount());

                                // Now delete the fs.chunks documents - to offload the database
                                MongoCollection fsChunksCollection = mongoDatabase.getCollection("fs.chunks")
                                DeleteResult deleteResult = fsChunksCollection.deleteMany(eq("files_id", fileId))
                                log.debug("Deleted chunks: " + deleteResult.getDeletedCount());

                                count++
                                countAll++
                            }

                        }


                    } catch (RuntimeException ex) {
                        throw ex
                    }

                    if (count >= nDocs.toInteger()) {
                        // Brake the loop
                        break
                    }

                }

            }

            log.info("Finished migrating documents for ${count.toString()} documents in the database ${database.name}")

        }

        return "Finished migrating ${countAll.toString()} documents"

    }

    private static String sanitizeForS3(String inputName) {
        String result = inputName.replaceAll("[^A-Za-z0-9_.\\-/]+", "_");

        try {
            result = URLEncoder.encode(result, StandardCharsets.UTF_8.toString());
        } catch (UnsupportedEncodingException e) {
            // Handle the exception
        }

        // Ensuring the length is under the 1024 bytes limit when URL-encoded.
        if (result.length() > 1024) {
            result = result.substring(0, 1024);
        }

        return result;
    }


}