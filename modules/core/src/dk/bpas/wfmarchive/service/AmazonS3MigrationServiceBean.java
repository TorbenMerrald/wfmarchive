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

    @Override
    public String ExecMoveFromS3ToMongoDb(final String tenant, final String databaseName, final String bucketPrefix, final String nDocs, final String nParallelUploadsLimit, final String nPermitsPerSecond) throws Exception {
        if (!StringGroovyMethods.asBoolean(tenant)) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant");
        }

        if (!StringGroovyMethods.asBoolean(bucketPrefix)) {
            throw new RuntimeException("BucketPrefix is empty - You need to specify prefix like 'RJL/RJ4'");
        }


        Database thisDatabase = databaseService.getDatabase(tenant, databaseName);

        if (thisDatabase.getIsS3enabled() != null && thisDatabase.getIsS3enabled()) {
            log.info("Migrating tenant: " + tenant + ", database: " + databaseName + ", nDocs: " + nDocs + ", nParallelUploadsLimit: " + nParallelUploadsLimit + ", nPermitsPerSecond: " + nPermitsPerSecond);
            //   MigrateDocumentsFromS3ToMongoDB(tenant, databaseName, bucketPrefix, Integer.parseInt(nDocs), Integer.parseInt(nParallelUploadsLimit));
            log.info("Finished migrating tenant: " + tenant + ", database: " + databaseName);
            return "Migration finished.";

        } else {
            return "S3 is not enabled for this database - migration is not possible";
        }
    }

  /*  private void MigrateDocumentsFromS3ToMongoDB(final String tenant, final String databaseName, final String bucketPrefix, final int nDocs, final int nParallelUploadsLimit) throws Exception {
        SecurityContext securityContext = AppContext.getSecurityContext();
        ExecutorService executorService = Executors.newFixedThreadPool(nParallelUploadsLimit);

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId = :tenant and e.name = :db")
                .parameter("tenant", tenant)
                .parameter("db", databaseName)
                .view("database-view")
                .list();

        final AtomicInteger countAll = new AtomicInteger();
        final List<CompletableFuture<Void>> futures = new ArrayList<>();

        try {
            databaseList.forEach(database -> {
                log.info("Starting to migrate documents from S3 to MongoDB for the tenant <" + tenant + "> database <" + database.getName() + ">");
                final MongoDatabase mongoDatabase = (MongoDatabase) mongoService.getMongoDatabase(database.getName());

                if (mongoDatabase != null) {
                    GridFSBucket gridFSBucket = GridFSBuckets.create(mongoDatabase);
                    final MongoCollection<Document> fsFilesCollection = mongoDatabase.getCollection("fs.files");

                    try (MongoCursor<Document> iterator = fsFilesCollection.find(Filters.regex("metadata.S3_key", "^" + bucketPrefix)).limit(nDocs).iterator()) {
                        final AtomicInteger count = new AtomicInteger();

                        while (iterator.hasNext()) {
                            Document doc = iterator.next();
                            count.incrementAndGet();
                            countAll.incrementAndGet();
                            futures.add(CompletableFuture.runAsync(() -> migrateDocument(securityContext, gridFSBucket, fsFilesCollection, doc), executorService));
                        }
                    }
                } else {
                    log.warning("Database " + database.getName() + " not found.");
                }
            });

            CompletableFuture<Void> allOf = CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
            allOf.get();

        } catch (InterruptedException | ExecutionException e) {
            log.severe("Error waiting for all futures to complete: " + e.getMessage());
            throw e;
        } finally {
            executorService.shutdown();
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        }
    }

    private void migrateDocument(final SecurityContext securityContext, final GridFSBucket gridFSBucket, final MongoCollection<Document> fsFilesCollection, Document doc) {
        try {
            AppContext.setSecurityContext(securityContext);
            final Document metaData = doc.get("metadata", Document.class);
            if (metaData != null) {
                final ObjectId originalFileId = doc.getObjectId("_id");
                final String fileName = doc.getString("filename");
                final String s3_bucket = amazonS3Config.getS3Bucketname();
                final String s3_key = metaData.getString("S3_key");
                log.info("Migrating file from S3 with key: " + s3_key);

                try (InputStream s3InputStream = amazonS3Service.openStream(s3_bucket, s3_key)) {
                    // Upload new file content
                    GridFSUploadOptions options = new GridFSUploadOptions().metadata(metaData);

                    // Manually insert the file chunks and file document to preserve the original _id
                    ObjectId newFileId = originalFileId; // Reuse the original fileId
                    uploadFileToGridFS(gridFSBucket, newFileId, fileName, s3InputStream, options);

                    // Preserve the original uploadDate and other necessary fields
                    Date uploadDate = doc.getDate("uploadDate");
                    long length = doc.getLong("length");
                    int chunkSize = doc.getInteger("chunkSize");
                    String md5 = doc.getString("md5");

                    // Update metadata to reflect changes and remove S3-related fields
                    metaData.put("old_S3_key", metaData.get("S3_key"));
                    metaData.put("old_S3_bucket", metaData.get("S3_bucket"));
                    metaData.put("old_S3_enabled", metaData.get("S3_enabled"));
                    metaData.remove("S3_key");
                    metaData.remove("S3_bucket");
                    metaData.remove("S3_enabled");

                    // Update the existing document in MongoDB
                    fsFilesCollection.updateOne(Filters.eq("_id", originalFileId), Updates.combine(
                            Updates.set("metadata", metaData),
                            Updates.set("filename", fileName),
                            Updates.set("uploadDate", uploadDate), // Preserve original uploadDate
                            Updates.set("length", length),
                            Updates.set("chunkSize", chunkSize),
                            Updates.set("md5", md5)
                    ));

                    log.info("Migrated file: " + fileName + " from S3 bucket: " + s3_bucket + " with key: " + s3_key);
                } catch (Exception e) {
                    log.severe("Error during migration: " + e.getMessage());
                    throw e; // Propagate exception
                }
            }
        } catch (Exception e) {
            log.severe("Error in CompletableFuture: " + e.getMessage());
            throw new RuntimeException(e.getMessage()); // Propagate exception as RuntimeException since CompletableFuture does not allow checked exceptions
        }
    }

    private void uploadFileToGridFS(GridFSBucket gridFSBucket, ObjectId fileId, String fileName, InputStream s3InputStream, GridFSUploadOptions options) throws IOException {
        // Create the GridFS file document manually
        Document fileDocument = new Document("_id", fileId)
                .append("filename", fileName)
                .append("uploadDate", new Date())
                .append("length", s3InputStream.available())
                .append("chunkSize", options.getChunkSizeBytes())
                .append("md5", ""); // You can calculate the md5 hash if necessary

        // Insert the file document into the fs.files collection
        gridFSBucket.getFilesCollection().insertOne(fileDocument);

        // Insert the file chunks manually
        byte[] buffer = new byte[options.getChunkSizeBytes()];
        int bytesRead;
        int chunkIndex = 0;
        while ((bytesRead = s3InputStream.read(buffer)) != -1) {
            Document chunk = new Document("files_id", fileId)
                    .append("n", chunkIndex)
                    .append("data", new Binary(buffer, 0, bytesRead));
            gridFSBucket.getChunksCollection().insertOne(chunk);
            chunkIndex++;
        }
    }*/


    @Override
    public String ExecCopyFromS3ToS3(final String tenant, final String databaseName, final String bucketPrefix, final String nDocs, final String nParallelUploadsLimit, final String nPermitsPerSecond) throws Exception {
        if (!StringGroovyMethods.asBoolean(tenant)) {
            throw new RuntimeException("Tenant is empty - You need to specify a tenant");
        }

        if (!StringGroovyMethods.asBoolean(bucketPrefix)) {
            throw new RuntimeException("BucketPrefix is empty - You need to specify a prefix like 'RJL/RJ4'");
        }

        Database thisDatabase = databaseService.getDatabase(tenant, databaseName);

        if (thisDatabase == null) {
            throw new RuntimeException("Error: The database cannot be found. Please check your inputs.");
        }

        if (thisDatabase.getIsS3enabled() != null && thisDatabase.getIsS3enabled()) {
            log.info("Copy S3 objects for tenant: " + tenant + ", database: " + databaseName + ", nDocs: " + nDocs + ", nParallelUploadsLimit: " + nParallelUploadsLimit + ", nPermitsPerSecond: " + nPermitsPerSecond);
            CopyS3StorageToNewPlace(tenant, databaseName, bucketPrefix, Integer.parseInt(nDocs), Integer.parseInt(nParallelUploadsLimit));
            log.info("Finished copying S3 objects for tenant: " + tenant + ", database: " + databaseName);
            return "Copy finished.";
        } else {
            return "S3 is not enabled for this database - copy is not possible";
        }
    }

    private void CopyS3StorageToNewPlace(final String tenant, final String databaseName, final String bucketPrefix, final int nDocs, final int nParallelUploadsLimit) throws Exception {
        SecurityContext securityContext = AppContext.getSecurityContext();
        ExecutorService executorService = Executors.newFixedThreadPool(nParallelUploadsLimit);

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId = :tenant and e.name = :db")
                .parameter("tenant", tenant)
                .parameter("db", databaseName)
                .view("database-view")
                .list();

        final AtomicInteger countAll = new AtomicInteger();
        final List<CompletableFuture<Void>> futures = new ArrayList<>();

        try {
            databaseList.forEach(database -> {
                log.info("Starting to copy S3 storage for the tenant <" + tenant + "> database <" + database.getName() + ">");
                final MongoDatabase mongoDatabase = (MongoDatabase) mongoService.getMongoDatabase(database.getName());

                if (mongoDatabase != null) {
                    final MongoCollection<Document> fsFilesCollection = mongoDatabase.getCollection("fs.files");

                    try (MongoCursor<Document> iterator = fsFilesCollection.find(Filters.regex("metadata.S3_key", "^" + bucketPrefix)).limit(nDocs).iterator()) {
                        final AtomicInteger count = new AtomicInteger();

                        while (iterator.hasNext()) {
                            Document doc = iterator.next();
                            count.incrementAndGet();
                            countAll.incrementAndGet();
                            futures.add(CompletableFuture.runAsync(() -> copyS3Document(securityContext, tenant, databaseName, doc, fsFilesCollection), executorService));
                        }
                    }
                } else {
                    log.warning("Database " + database.getName() + " not found.");
                }
            });

            CompletableFuture<Void> allOf = CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
            allOf.get();

        } catch (InterruptedException | ExecutionException e) {
            log.severe("Error waiting for all futures to complete: " + e.getMessage());
            throw e;
        } finally {
            executorService.shutdown();
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        }
    }

    private void copyS3Document(final SecurityContext securityContext, String tenant, String databaseName, Document doc, MongoCollection<Document> fsFilesCollection) {
        try {
            AppContext.setSecurityContext(securityContext);
            final Document metaData = doc.get("metadata", Document.class);
            if (metaData != null) {
                final ObjectId fileId = doc.getObjectId("_id");
                final String fileName = doc.getString("filename");
                final String s3_bucket = amazonS3Config.getS3Bucketname();
                final String s3_key = metaData.getString("S3_key");
                final String new_s3_key = tenant + "/" + databaseName + "/" + getStorageDir(getSortDate(metaData)) + "/" + fileId + "_" + sanitizeForS3(fileName);
                log.info("Copying file from S3 with key: " + s3_key + " to new key: " + new_s3_key);

                // Perform the copy operation
                String copyResult = amazonS3Service.copyObject(s3_bucket, s3_key, s3_bucket, new_s3_key);
                log.info(copyResult);

                // Update the metadata in MongoDB
                metaData.put("S3_oldkey", s3_key);
                metaData.put("S3_key", new_s3_key);
                metaData.put("S3_bucket", s3_bucket);
                metaData.put("S3_enabled", "1");

                fsFilesCollection.updateOne(Filters.eq("_id", fileId), Updates.set("metadata", metaData));
                log.info("Updated metadata for file: " + fileName + " with new S3 key: " + new_s3_key);
            }
        } catch (Exception e) {
            log.severe("Error in CompletableFuture: " + e.getMessage());
            throw new RuntimeException(e.getMessage()); // Propagate exception as RuntimeException since CompletableFuture does not allow checked exceptions
        }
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
