package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.sys.AppContext;
import com.haulmont.cuba.core.sys.SecurityContext;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import dk.bpas.wfmarchive.config.AmazonS3Config;
import dk.bpas.wfmarchive.entity.Database;
import org.apache.commons.lang3.StringUtils;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.codehaus.groovy.runtime.StringGroovyMethods;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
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
    @Inject
    private ApplicationContext applicationContext;

    @Override
    public String Exec(final String tenant, final String databaseName, final String nDocs, final String nParallelUploadsLimit, final String nPermitsPerSecond) {
        if (!StringGroovyMethods.asBoolean(tenant)) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant");
        }

        Database thisDatabase = databaseService.getDatabase(tenant, databaseName);

        if (thisDatabase.getIsS3enabled() != null && thisDatabase.getIsS3enabled()) {
            log.info("Migrating tenant: " + tenant + ", database: " + databaseName + ", nDocs: " + nDocs + ", nParallelUploadsLimit: " + nParallelUploadsLimit + ", nPermitsPerSecond: " + nPermitsPerSecond);
            MigrateDocumentsToAmazonS3(tenant, databaseName, Integer.parseInt(nDocs), Integer.parseInt(nParallelUploadsLimit));
            log.info("Finished migrating tenant: " + tenant + ", database: " + databaseName);
            return "Migration finished.";

        } else {
            return "S3 is not enabled for this database - migration is not possible";
        }
    }

    private void MigrateDocumentsToAmazonS3(final String tenant, final String databaseName, final int nDocs, final int nParallelUploadsLimit) {

        SecurityContext securityContext = AppContext.getSecurityContext();

        // Create an ExecutorService with a fixed number of threads
        ExecutorService executorService = Executors.newFixedThreadPool(nParallelUploadsLimit);

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId = :tenant and e.name=:db")
                .parameter("tenant", tenant).parameter("db", databaseName).view("database-view").list();

        final AtomicInteger countAll = new AtomicInteger();
        final List<CompletableFuture<Void>> futures = new ArrayList<>();

        databaseList.forEach(database -> {
            log.info("Starting to migrate documents to S3 for the tenant <" + tenant + "> database <" + database.getName() + ">");

            final MongoDatabase mongoDatabase = (MongoDatabase) mongoService.getMongoDatabase(database.getName());

            if (mongoDatabase != null) {
                GridFSBucket gridFSBucket = GridFSBuckets.create(mongoDatabase);
                final MongoCollection<Document> fsFilesCollection = mongoDatabase.getCollection("fs.files");
                try (MongoCursor<Document> iterator = fsFilesCollection.find(Filters.exists("metadata.S3_key", false)).limit(nDocs).iterator()) {
                    final AtomicInteger count = new AtomicInteger();

                    while (iterator.hasNext()) {
                        Document doc = iterator.next();

                        count.incrementAndGet();
                        countAll.incrementAndGet();

                        futures.add(CompletableFuture.runAsync(() -> {
                            try {
                                AppContext.setSecurityContext(securityContext);

                                final Document metaData = doc.get("metadata", Document.class);
                                if (metaData != null) {
                                    final ObjectId fileId = doc.getObjectId("_id");
                                    final String fileName = doc.getString("filename");
                                    final String contentType = doc.getString("contentType");
                                    final long length = doc.getLong("length");

                                    final String s3_bucket = amazonS3Config.getS3Bucketname();
                                    final String s3_key = tenant + "/" + databaseName + "/" + getStorageDir(getSortDate(metaData)) + "/" + fileId + "_" + sanitizeForS3(fileName);

                                    log.info("Migrating file: " + fileName + " to S3 bucket: " + s3_bucket + " with key: " + s3_key);

                                    try (InputStream fileInputStream = gridFSBucket.openDownloadStream(fileId)) {
                                        amazonS3Service.saveFile(s3_bucket, s3_key, contentType, fileInputStream, length);

                                        metaData.put("S3_enabled", "1");
                                        metaData.put("S3_bucket", s3_bucket);
                                        metaData.put("S3_key", s3_key);

                                        fsFilesCollection.updateOne(Filters.eq("_id", fileId), Updates.set("metadata", metaData));
                                        mongoDatabase.getCollection("fs.chunks").deleteMany(Filters.eq("files_id", fileId));

                                    } catch (Exception e) {
                                        log.severe(e.getMessage());
                                        throw e;
                                    }
                                }
                            } catch (Exception e) {
                                log.severe("Error during migration: " + e.getMessage());
                            }
                        }, executorService).exceptionally(ex -> {
                            if (ex instanceof CompletionException && ex.getCause() != null) {
                                log.severe("Error in CompletableFuture: " + ex.getCause().getMessage());
                            } else {
                                log.severe("Error in CompletableFuture: " + ex.getMessage());
                            }
                            return null;
                        }));

                    }

                }
                ;


            } else {
                log.warning("Database " + database.getName() + " not found.");
            }
        });

        // Wait until all threads are done
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        // Shut down the executor service when you're done
        executorService.shutdown();
        try {
            // Wait for existing tasks to terminate, but no longer than 5 minutes
            if (!executorService.awaitTermination(5, TimeUnit.MINUTES)) {
                executorService.shutdownNow(); // Cancel currently executing tasks
                // Wait a bit more for tasks to respond to being cancelled
                if (!executorService.awaitTermination(60, TimeUnit.SECONDS))
                    log.severe("Executor service did not terminate");
            }
        } catch (InterruptedException ie) {
            // (Re-)Cancel if current thread also interrupted
            executorService.shutdownNow();
            // Preserve interrupt status
            Thread.currentThread().interrupt();
        }

        log.info("Finished migrating documents for " + countAll.get() + " documents in all databases.");
    }

 /*

 // Nedenstående kode overfører ca 17 dokumenter i sekundet. Det er for langsomt.

 private void MigrateDocumentsToAmazonS3(final String tenant, final String databaseName, final int nDocs, final int nParallel) {
        SecurityContext securityContext = AppContext.getSecurityContext();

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
                MongoCursor<Document> iterator = fsFilesCollection.find(Filters.exists("metadata.S3_key", false)).limit(nDocs).iterator();

                final AtomicInteger count = new AtomicInteger();

                while (iterator.hasNext()) {
                    Document doc = iterator.next();

                    count.incrementAndGet();
                    countAll.incrementAndGet();

                    try {
                        AppContext.setSecurityContext(securityContext);

                        final Document metaData = doc.get("metadata", Document.class);
                        if (metaData != null) {
                            final ObjectId fileId = doc.getObjectId("_id");
                            final String fileName = doc.getString("filename");
                            final String contentType = doc.getString("contentType");
                            final long length = doc.getLong("length");

                            final String s3_bucket = amazonS3Config.getS3Bucketname();
                            final String s3_key = tenant + "/" + databaseName + "/" + getStorageDir(getSortDate(metaData)) + "/" + fileId + "_" + sanitizeForS3(fileName);

                            log.info("Migrating file: " + fileName + " to S3 bucket: " + s3_bucket + " with key: " + s3_key);

                            try (InputStream fileInputStream = gridFSBucket.openDownloadStream(fileId)) {
                                amazonS3Service.saveFile(s3_bucket, s3_key, contentType, fileInputStream, length);

                                metaData.put("S3_enabled", "1");
                                metaData.put("S3_bucket", s3_bucket);
                                metaData.put("S3_key", s3_key);

                                fsFilesCollection.updateOne(Filters.eq("_id", fileId), Updates.set("metadata", metaData));
                                mongoDatabase.getCollection("fs.chunks").deleteMany(Filters.eq("files_id", fileId));

                            } catch (Exception e) {
                                log.severe(e.getMessage());
                                throw new RuntimeException(e.getMessage());
                            }
                        }
                    } catch (Exception e) {
                        log.severe("Error during migration: " + e.getMessage());
                    }

                }

            } else {
                log.warning("Database " + database.getName() + " not found.");
            }
        });

        log.info("Finished migrating documents for " + countAll.get() + " documents in all databases.");
    }
*/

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


    private static String getStorageDir(LocalDate createDate) {
        return String.format("%d/%s", createDate.getYear(),
                StringUtils.leftPad(String.valueOf(createDate.getMonthValue()), 2, '0'));
    }


    static LocalDate getSortDate(Document metaData) {
        LocalDate sortdate;
        Instant instant;
        if (metaData.containsKey("sortdate")) {
            Object tmpdate = metaData.get("sortdate");
            if (tmpdate instanceof String) {
                sortdate = LocalDate.parse(tmpdate.toString(), DateTimeFormatter.ofPattern("yyyyMMdd"));
            } else {
                instant = metaData.getDate("sortdate").toInstant();
                ZonedDateTime zonedDateTime = instant.atZone(ZoneId.systemDefault());
                sortdate = zonedDateTime.toLocalDate();
            }
        } else {
            sortdate = LocalDate.now();
        }

        return sortdate;
    }
}
