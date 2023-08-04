package dk.bpas.wfmarchive.service;

import com.google.common.util.concurrent.RateLimiter;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.global.FileStorageException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import dk.bpas.wfmarchive.config.AmazonS3Config;
import dk.bpas.wfmarchive.entity.Database;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.codehaus.groovy.runtime.StringGroovyMethods;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

@Service(AmazonS3MigrationService.NAME)
public class AmazonS3MigrationServiceBean implements AmazonS3MigrationService {

    private static final Logger log = Logger.getLogger(AmazonS3MigrationServiceBean.class.getName());

    @Inject
    private MongoService mongoService;
    @Inject
    private AmazonS3Service amazonS3Service;
    @Inject
    private AmazonS3Config amazonS3Config;
    @Inject
    private DatabaseService databaseService;
    @Inject
    private DataManager dataManager;

    @Override
    public String Exec(final String tenant, final String databaseName, final String nDocs, final String nParallelUploadsLimit, final String nPermitsPerSecond) {
        if (!StringGroovyMethods.asBoolean(tenant)) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant");
        }

        Database thisDatabase = databaseService.getDatabase(tenant, databaseName);

        if (thisDatabase.getIsS3enabled()) {
            log.info("Migrating tenant: " + tenant + ", database: " + databaseName + ", nDocs: " + nDocs + ", nParallelUploadsLimit: " + nParallelUploadsLimit + ", nPermitsPerSecond: " + nPermitsPerSecond);
            MigrateDocumentsToAmazonS3(tenant, databaseName, Integer.parseInt(nDocs), Integer.parseInt(nParallelUploadsLimit), Double.parseDouble(nPermitsPerSecond));
            log.info("Finished migrating tenant: " + tenant + ", database: " + databaseName);
            return "Migration finished.";

        } else {
            return "S3 is not enabled for this database - migration is not possible";
        }
    }

    private void MigrateDocumentsToAmazonS3(final String tenant, final String databaseName, final int nDocs, final int parallelUploadsLimit, final double permitsPerSecond) {
        // Define semaphore for concurrent uploads limit and rate limiter for uploads per second
        final Semaphore semaphore = new Semaphore(parallelUploadsLimit);
        final RateLimiter rateLimiter = RateLimiter.create(permitsPerSecond);

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId = :tenant and e.name=:db")
                .parameter("tenant", tenant).parameter("db", databaseName).view("database-view").list();

        final AtomicInteger countAll = new AtomicInteger();

        databaseList.forEach(database -> {
            log.info("Starting to migrate documents to S3 for the tenant <" + tenant + "> database <" + database.getName() + ">");

            final MongoDatabase mongoDatabase = (MongoDatabase) mongoService.getMongoDatabase(database.getName());

            if (mongoDatabase != null) {
                GridFSBucket gridFSBucket = GridFSBuckets.create(mongoDatabase);
                final MongoCollection<Document> fsFilesCollection = mongoDatabase.getCollection("fs.files");
                MongoCursor<Document> iterator = fsFilesCollection.find(Filters.exists("metadata.S3_key", false)).iterator();

                final List<CompletableFuture<Void>> futures = new ArrayList<>();
                final AtomicInteger count = new AtomicInteger();

                while (iterator.hasNext() && count.get() < nDocs) {
                    Document doc = iterator.next();

                    final Document metaData = doc.get("metadata", Document.class);
                    if (metaData != null) {
                        final ObjectId fileId = doc.getObjectId("_id");
                        final String fileName = doc.getString("filename");
                        final String contentType = doc.getString("contentType");
                        final long length = doc.getLong("length");

                        // Now store the correct file in S3, using the present bucket and calculated key
                        final String s3_bucket = amazonS3Config.getS3Bucketname();
                        final String s3_key = tenant + "/" + databaseName + "/" + fileId + "_" + sanitizeForS3(fileName);

                        // Acquire a permit from the semaphore before starting an upload
                        try {
                            semaphore.acquire();
                            // Acquire a permit from the rate limiter (this will block if we're exceeding the rate limit)
                            rateLimiter.acquire();

                            futures.add(CompletableFuture.runAsync(() -> {
                                try (InputStream fileInputStream = gridFSBucket.openDownloadStream(fileId)) {
                                    amazonS3Service.saveFile(s3_bucket, s3_key, contentType, fileInputStream, length);

                                    metaData.put("S3_enabled", "1");
                                    metaData.put("S3_bucket", s3_bucket);
                                    metaData.put("S3_key", s3_key);

                                    // Update the metadata in the database
                                    fsFilesCollection.updateOne(Filters.eq("_id", fileId), Updates.set("metadata", metaData));

                                    // Now delete the fs.chunks documents - to offload the database
                                    mongoDatabase.getCollection("fs.chunks").deleteMany(Filters.eq("files_id", fileId));
                                } catch (Exception e) {
                                    // Handle the exception accordingly
                                    try {
                                        throw e;
                                    } catch (FileStorageException ex) {
                                        throw new RuntimeException(ex);
                                    } catch (IOException ex) {
                                        throw new RuntimeException(ex);
                                    }
                                } finally {
                                    // Ensure the permit is released in case of any exceptions
                                    semaphore.release();
                                }
                            }));

                            count.incrementAndGet();
                            countAll.incrementAndGet();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            // handle the exception
                        }
                    }
                }

                // Wait for all uploads to complete
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
                log.info("Finished migrating documents for " + count.get() + " documents in the database " + database.getName());

            } else {
                log.warning("Database " + database.getName() + " not found.");
            }
        });
        log.info("Finished migrating documents for " + countAll.get() + " documents in all databases.");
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
