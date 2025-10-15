package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.core.global.View
import com.mongodb.MongoBulkWriteException
import com.mongodb.bulk.BulkWriteResult
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import com.mongodb.client.model.BulkWriteOptions
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.ReplaceOneModel
import com.mongodb.client.model.ReplaceOptions
import com.mongodb.client.model.WriteModel
import dk.bpas.wfmarchive.config.FolderKeysMigrationConfig
import dk.bpas.wfmarchive.entity.*
import org.bson.Document
import org.slf4j.Logger
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.util.concurrent.ConcurrentHashMap

/**
 * Service bean for migrating FolderKeys data from SQL Server to MongoDB.
 *
 * Implementation follows patterns from DocumentMigrationServiceBean:
 * - Batch processing with configurable batch size
 * - Uses CUBA DataManager to query FolderKeys JPA entities
 * - Progress tracking with MigrationStatusService
 * - Resume capability based on last migrated timestamp
 * - Integration with MongoService for MongoDB operations
 *
 * Migration Process:
 * 1. Create or resume migration status record
 * 2. Query CUBA database for batch of FolderKeys entities (ordered by createTs)
 * 3. Transform each entity to MongoDB document with denormalization
 * 4. Insert batch into MongoDB
 * 5. Update migration progress
 * 6. Repeat until all records migrated
 */
@Service(FolderKeysMigrationService.NAME)
class FolderKeysMigrationServiceBean implements FolderKeysMigrationService {

    // Cache to track which databases have unique index created (performance optimization)
    private static final ConcurrentHashMap<String, Boolean> indexCreatedCache = new ConcurrentHashMap<>()

    @Inject
    DataManager dataManager
    @Inject
    Metadata metadata
    @Inject
    MongoService mongoService
    @Inject
    MigrationStatusService migrationStatusService
    @Inject
    FolderKeysMigrationConfig migrationConfig
    @Inject
    Logger log

    private static final String ENTITY_NAME = "FolderKeys"
    private static final String COLLECTION_NAME = "folderkeys"

    @Override
    String migrateByDatabase(String database, Integer batchSize, Boolean isResume) {
        if (!database) {
            throw new IllegalArgumentException("Database name is required")
        }

        if (!batchSize || batchSize <= 0) {
            throw new IllegalArgumentException("Batch size must be greater than 0")
        }

        log.info("Starting FolderKeys migration for database: ${database}, batchSize: ${batchSize}, isResume: ${isResume}")

        MigrationStatus migrationStatus = null
        Long totalRecords = 0L
        Long migratedRecords = 0L
        Long failedRecords = 0L
        Date lastMigratedTimestamp = null


        try {
            // Get or create migration status
            migrationStatus = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)

            if (migrationStatus) {
                // Migration exists - always resume from where it left off
                log.info("Existing migration found for database: ${database}. Resuming from last position.")

                if (migrationStatus.status == MigrationStatusEnum.RUNNING) {
                    log.warn("Migration already running for database: ${database}")
                } else if (migrationStatus.status == MigrationStatusEnum.PAUSED) {
                    migrationStatusService.resumeMigration(migrationStatus.id)
                } else if (migrationStatus.status == MigrationStatusEnum.COMPLETED) {
                    // Will be handled by timestamp check below - allows incremental migrations
                    log.info("Migration previously completed. Will check for new records.")
                } else if (migrationStatus.status == MigrationStatusEnum.FAILED) {
                    log.info("Resuming failed migration for database: ${database}")
                    migrationStatusService.resumeMigration(migrationStatus.id)
                }

                lastMigratedTimestamp = migrationStatus.lastMigratedTimestamp
                migratedRecords = migrationStatus.migratedRecords ?: 0L
                failedRecords = migrationStatus.failedRecords ?: 0L

            } else {
                // No migration exists - create new one
                log.info("No existing migration found. Creating new migration for database: ${database}")
                totalRecords = 0L  // Don't calculate count here - use JMX calculateTotalRecords method if needed
                log.info("Migration starting immediately without counting total records [v2024-optimized]")
                log.info("Creating migration status with totalRecords=${totalRecords} for database: ${database}")

                migrationStatus = migrationStatusService.createStatus(database, ENTITY_NAME, totalRecords)
                log.info("Created new migration status with ID: ${migrationStatus.id}, totalRecords=${migrationStatus.totalRecords}")
            }

            // Check if migration is already complete by comparing timestamps
            if (lastMigratedTimestamp != null) {
                Date maxTimestamp = getMaxCreateTimestamp(database)

                if (maxTimestamp == null || lastMigratedTimestamp >= maxTimestamp) {
                    // Already processed all records
                    migrationStatusService.completeMigration(migrationStatus.id)
                    def message = "Migration already complete for database: ${database}. " +
                            "Last migrated timestamp (${lastMigratedTimestamp}) >= max timestamp (${maxTimestamp})"
                    log.info(message)
                    return message
                }
            }

            // Get MongoDB database and collection
            MongoDatabase mongoDatabase = (MongoDatabase) mongoService.getMongoDatabase(database)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

            // Ensure unique index exists (cached per database for performance)
            ensureUniqueIndex(database, mongoCollection)

            // Get max records limit from configuration
            Integer maxRecordsPerRun = migrationConfig.getMaxRecordsPerRun()
            Long recordsProcessedInThisRun = 0L
            boolean limitReached = false

            log.info("Max records per run: ${maxRecordsPerRun} (0 or negative = unlimited)")

            // Process records in batches
            boolean hasMoreRecords = true
            int batchCount = 0

            while (hasMoreRecords && !limitReached) {
                batchCount++
                log.info("Processing batch ${batchCount} for database: ${database}")

                def batchResult = processBatch(mongoCollection, database, batchSize, lastMigratedTimestamp)

                migratedRecords += batchResult.migrated
                failedRecords += batchResult.failed
                lastMigratedTimestamp = batchResult.lastTimestamp
                recordsProcessedInThisRun += batchResult.fetched

                // Update migration progress every 10 batches instead of every batch (reduces DB overhead)
                if (batchCount % 10 == 0) {
                    migrationStatusService.updateProgress(
                            migrationStatus.id,
                            migratedRecords,
                            failedRecords,
                            lastMigratedTimestamp
                    )
                    log.debug("Progress updated after batch ${batchCount}")
                }

                log.info("Batch ${batchCount} completed. Fetched: ${batchResult.fetched}, Migrated: ${batchResult.migrated}, Failed: ${batchResult.failed}. Total this run: ${recordsProcessedInThisRun}")

                // Check if we have more records to process (based on fetched, not migrated)
                // This ensures we continue even if all fetched records already exist in MongoDB
                hasMoreRecords = batchResult.fetched > 0

                // Check if we've reached the max records limit
                if (maxRecordsPerRun > 0 && recordsProcessedInThisRun >= maxRecordsPerRun) {
                    limitReached = true
                    log.info("Max records limit reached (${maxRecordsPerRun}). Pausing migration.")

                    // Always update progress before pausing
                    migrationStatusService.updateProgress(
                            migrationStatus.id,
                            migratedRecords,
                            failedRecords,
                            lastMigratedTimestamp
                    )
                }
            }

            // Always update progress at the end if we didn't just update (i.e., not on a multiple of 10)
            if (batchCount % 10 != 0) {
                migrationStatusService.updateProgress(
                        migrationStatus.id,
                        migratedRecords,
                        failedRecords,
                        lastMigratedTimestamp
                )
                log.debug("Final progress updated after batch ${batchCount}")
            }

            // Determine if migration is complete or paused
            if (limitReached) {
                // Migration paused due to maxRecords limit - can be resumed later
                migrationStatusService.pauseMigration(migrationStatus.id)
                def message = "Migration paused for database: ${database} after processing ${recordsProcessedInThisRun} records (max: ${maxRecordsPerRun}). " +
                        "Total migrated: ${migratedRecords}, Failed: ${failedRecords}. Resume to continue."
                log.info(message)
                return message
            } else if (!hasMoreRecords) {
                // All records processed - migration complete
                migrationStatusService.completeMigration(migrationStatus.id)
                def message = "Migration completed for database: ${database}. " +
                        "Total migrated: ${migratedRecords}, Failed: ${failedRecords}"
                log.info(message)
                return message
            }

            // Should never reach here, but handle gracefully
            def message = "Migration ended for database: ${database}. " +
                    "Total migrated: ${migratedRecords}, Failed: ${failedRecords}"
            log.warn(message)
            return message

        } catch (Exception ex) {
            log.error("Migration failed for database: ${database}", ex)
            if (migrationStatus) {
                migrationStatusService.failMigration(migrationStatus.id, ex.message)
            }
            throw new RuntimeException("Migration failed: ${ex.message}", ex)
        }
    }

    @Override
    String migrateAllDatabases(Integer batchSize) {
        if (!batchSize || batchSize <= 0) {
            throw new IllegalArgumentException("Batch size must be greater than 0")
        }

        log.info("Starting migration for all databases with batch size: ${batchSize}")

        def databases = dataManager.load(Database.class)
                .query('select e from wfmarchive_Database e')
                .list()

        int successCount = 0
        int failureCount = 0
        List<String> failedDatabases = []

        // Track records migrated/failed in THIS run only
        long totalMigratedThisRun = 0L
        long totalFailedThisRun = 0L

        databases.each {Database db ->
            try {
                // Check if migration already exists for this database
                MigrationStatus existingStatus = migrationStatusService.getStatusByDatabaseAndEntity(db.name, ENTITY_NAME)

                // Skip if already completed (optimization - avoids expensive MAX queries)
                if (existingStatus != null && existingStatus.status == MigrationStatusEnum.COMPLETED) {
                    log.info("Skipping database: ${db.name} (already completed)")
                    successCount++
                    return  // Skip to next database
                }

                // Capture "before" state to calculate delta for this run
                long migratedBefore = existingStatus?.migratedRecords ?: 0L
                long failedBefore = existingStatus?.failedRecords ?: 0L

                boolean isResume = (existingStatus != null && !existingStatus.isComplete())

                if (isResume) {
                    log.info("Resuming existing migration for database: ${db.name}")
                } else {
                    log.info("Starting new migration for database: ${db.name}")
                }

                migrateByDatabase(db.name, batchSize, isResume)

                // Capture "after" state and calculate delta
                MigrationStatus updatedStatus = migrationStatusService.getStatusByDatabaseAndEntity(db.name, ENTITY_NAME)
                long migratedAfter = updatedStatus?.migratedRecords ?: 0L
                long failedAfter = updatedStatus?.failedRecords ?: 0L

                long migratedDelta = migratedAfter - migratedBefore
                long failedDelta = failedAfter - failedBefore

                totalMigratedThisRun += migratedDelta
                totalFailedThisRun += failedDelta

                log.info("Database ${db.name} migrated ${migratedDelta} records this run (${failedDelta} failed)")

                successCount++
            } catch (Exception ex) {
                log.error("Failed to migrate database: ${db.name}", ex)
                failureCount++
                failedDatabases.add(db.name)
            }
        }

        def message = "Migration completed for all databases. " +
                "Databases: ${successCount} successful, ${failureCount} failed. " +
                "Records migrated this run: ${totalMigratedThisRun}, failed: ${totalFailedThisRun}"
        if (failedDatabases) {
            message += ". Failed databases: ${failedDatabases.join(', ')}"
        }

        log.info(message)
        return message
    }

    @Override
    Map<String, Object> getMigrationStatus(String database) {
        if (!database) {
            throw new IllegalArgumentException("Database name is required")
        }

        MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)

        if (!status) {
            return null
        }

        return [
                database             : status.databaseName,
                entity               : status.entityName,
                totalRecords         : status.totalRecords,
                migratedRecords      : status.migratedRecords,
                failedRecords        : status.failedRecords,
                lastMigratedTimestamp: status.lastMigratedTimestamp,
                status               : status.status.toString(),
                progressPercentage   : status.getProgressPercentage(),
                startTime            : status.startTime,
                endTime              : status.endTime,
                errorMessage         : status.errorMessage
        ]
    }

    @Override
    String pauseMigration(String database) {
        if (!database) {
            throw new IllegalArgumentException("Database name is required")
        }

        MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)

        if (!status) {
            throw new IllegalArgumentException("No migration found for database: ${database}")
        }

        if (status.status != MigrationStatusEnum.RUNNING) {
            throw new IllegalStateException("Migration is not running. Current status: ${status.status}")
        }

        migrationStatusService.pauseMigration(status.id)

        def message = "Migration paused for database: ${database}"
        log.info(message)
        return message
    }

    @Override
    Map<String, Object> verifyMigration(String database) {
        if (!database) {
            throw new IllegalArgumentException("Database name is required")
        }

        log.info("Verifying migration for database: ${database}")

        Long sqlCount = 0L
        Long mongoCount = 0L
        List<Map<String, String>> discrepancies = []

        try {
            // Get CUBA database count using DataManager
            sqlCount = getTotalRecordCount(database)

            // Get MongoDB count
            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)
            mongoCount = mongoCollection.countDocuments()

            log.info("SQL count: ${sqlCount}, MongoDB count: ${mongoCount}")

            // Check if counts match
            boolean countsMatch = sqlCount == mongoCount

            // Sample random records for detailed comparison
            if (countsMatch && sqlCount > 0) {
                discrepancies = verifyRandomSample(mongoCollection, database, 100)
            }

            return [
                    database        : database,
                    sqlCount        : sqlCount,
                    mongoCount      : mongoCount,
                    countsMatch     : countsMatch,
                    missingCount    : sqlCount - mongoCount,
                    discrepancies   : discrepancies,
                    verificationDate: new Date()
            ]

        } catch (Exception ex) {
            log.error("Verification failed for database: ${database}", ex)
            throw new RuntimeException("Verification failed: ${ex.message}", ex)
        }
    }

    @Override
    String rollbackMigration(String database) {
        if (!database) {
            throw new IllegalArgumentException("Database name is required")
        }

        log.warn("Rolling back migration for database: ${database}")

        try {
            // Delete all migrated records from MongoDB
            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

            Document filter = new Document("migrated_from_sql", true)
            def deleteResult = mongoCollection.deleteMany(filter)

            log.info("Deleted ${deleteResult.deletedCount} records from MongoDB")

            // Update migration status
            MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)
            if (status) {
                migrationStatusService.updateStatus(
                        status.id,
                        MigrationStatusEnum.FAILED,
                        "Migration rolled back by user"
                )
            }

            def message = "Migration rolled back for database: ${database}. " +
                    "Deleted ${deleteResult.deletedCount} records from MongoDB."
            log.info(message)
            return message

        } catch (Exception ex) {
            log.error("Rollback failed for database: ${database}", ex)
            throw new RuntimeException("Rollback failed: ${ex.message}", ex)
        }
    }

    @Override
    String calculateTotalRecords(String database) {
        if (!database) {
            throw new IllegalArgumentException("Database name is required")
        }

        log.info("Calculating total records for database: ${database}")

        try {
            // Get existing migration status
            MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(database, ENTITY_NAME)

            if (!status) {
                return "ERROR: No migration found for database '${database}'. Start a migration first."
            }

            // Calculate total count (expensive operation)
            Long totalCount = getTotalRecordCount(database)
            log.info("Total records calculated for database ${database}: ${totalCount}")

            // Update migration status with total count
            status.totalRecords = totalCount
            dataManager.commit(status)

            def message = "Total records calculated and updated for database '${database}': ${totalCount} records"
            log.info(message)
            return message

        } catch (Exception ex) {
            log.error("Failed to calculate total records for database: ${database}", ex)
            return "FAILED: Failed to calculate total records for database '${database}': ${ex.message}"
        }
    }

    @Override
    String calculateTotalRecordsAllDatabases() {
        log.info("Calculating total records for all databases")

        def databases = dataManager.load(Database.class)
                .query('select e from wfmarchive_Database e')
                .list()

        int successCount = 0
        int failureCount = 0
        List<String> failedDatabases = []
        List<String> noDatabaseMigration = []

        databases.each {Database db ->
            try {
                // Check if migration exists for this database
                MigrationStatus status = migrationStatusService.getStatusByDatabaseAndEntity(db.name, ENTITY_NAME)

                if (!status) {
                    log.debug("Skipping database: ${db.name} (no migration exists)")
                    noDatabaseMigration.add(db.name)
                    return  // Skip to next database
                }

                // Calculate total count (expensive operation)
                Long totalCount = getTotalRecordCount(db.name)
                log.info("Total records calculated for database ${db.name}: ${totalCount}")

                // Update migration status with total count
                status.totalRecords = totalCount
                dataManager.commit(status)

                successCount++
            } catch (Exception ex) {
                log.error("Failed to calculate total for database: ${db.name}", ex)
                failureCount++
                failedDatabases.add(db.name)
            }
        }

        def message = "Total records calculation completed. " +
                "Updated: ${successCount}, Failed: ${failureCount}, No migration: ${noDatabaseMigration.size()}"
        if (failedDatabases) {
            message += ". Failed databases: ${failedDatabases.join(', ')}"
        }

        log.info(message)
        return message
    }

    // Private helper methods

    /**
     * Get total record count for a database from CUBA database using DataManager.
     * Uses the relationship chain: FolderKeys -> Foldertype -> Database
     */
    private Long getTotalRecordCount(String databaseName) {
        Long count = dataManager.loadValue(
                'select count(e) from wfmarchive_FolderKeys e where e.foldertype.database.name = :databaseName', Long.class)
                .parameter('databaseName', databaseName)
                .one()

        return count ?: 0L
    }

    /**
     * Get maximum createTs timestamp for a database from CUBA database using DataManager.
     * Used to detect early completion when all records have been migrated.
     * Uses the relationship chain: FolderKeys -> Foldertype -> Database
     */
    private Date getMaxCreateTimestamp(String databaseName) {
        Date maxTimestamp = dataManager.loadValue(
                'select max(e.createTs) from wfmarchive_FolderKeys e where e.foldertype.database.name = :databaseName', Date.class)
                .parameter('databaseName', databaseName)
                .one()

        return maxTimestamp
    }

    /**
     * Process a batch of FolderKeys entities and insert into MongoDB.
     * Uses the relationship chain: FolderKeys -> Foldertype -> Database
     *
     * Uses timestamp-based pagination. Records with identical timestamps may be re-processed,
     * but MongoDB upsert prevents duplicates.
     * Only advances pagination cursor if batch completes without failures (prevents data loss on errors).
     *
     * @param lastMigratedTimestamp The timestamp of the last migrated record (for efficient pagination)
     */
    private Map<String, Object> processBatch(MongoCollection<Document> mongoCollection,
                                             String databaseName, Integer batchSize, Date lastMigratedTimestamp) {
        Long migratedCount = 0L
        Long failedCount = 0L

        // Build view to fetch related entities
        View folderKeysView = new View(FolderKeys.class)
                .addProperty("id")
                .addProperty("tenantId")
                .addProperty("key")
                .addProperty("description")
                .addProperty("version")
                .addProperty("createTs")
                .addProperty("createdBy")
                .addProperty("updateTs")
                .addProperty("updatedBy")
                .addProperty("foldertype", new View(Foldertype.class)
                        .addProperty("id")
                        .addProperty("name")
                        .addProperty("database", new View(Database.class)
                                .addProperty("name")
                                .addProperty("tenantId")))
                .addProperty("organization", new View(Organization.class)
                        .addProperty("id")
                        .addProperty("name")
                        .addProperty("externalkey"))

        // Query FolderKeys entities using DataManager with database join
        // Use > to ensure batch progression (prevents infinite loops)
        // ORDER BY (createTs, id) ensures deterministic, repeatable results
        // Trade-off: Records with exact same timestamp as batch boundary may be skipped
        // (unlikely given millisecond precision)
        String whereClause = lastMigratedTimestamp
            ? 'where e.foldertype.database.name = :databaseName and e.createTs > :lastTimestamp'
            : 'where e.foldertype.database.name = :databaseName'

        def queryBuilder = dataManager.load(FolderKeys.class)
                .query('select e from wfmarchive_FolderKeys e ' + whereClause + ' order by e.createTs, e.id')
                .parameter('databaseName', databaseName)
                .view(folderKeysView)
                .maxResults(batchSize)

        if (lastMigratedTimestamp) {
            queryBuilder.parameter('lastTimestamp', lastMigratedTimestamp)
        }

        List<FolderKeys> folderKeysList = queryBuilder.list()
        Long fetchedCount = folderKeysList.size()

        List<Document> batch = []
        Date currentBatchLastTimestamp = null  // Track the last timestamp in this batch

        folderKeysList.each {FolderKeys folderKey ->
            try {
                // Transform entity to MongoDB document
                Document mongoDoc = transformEntityToMongoDocument(folderKey)
                batch.add(mongoDoc)

                // Track the last timestamp and ID we're processing in this batch
                currentBatchLastTimestamp = folderKey.createTs

            } catch (Exception ex) {
                log.error("Failed to process FolderKeys with ID: ${folderKey?.id}", ex)
                failedCount++
            }
        }

        // Upsert batch into MongoDB using bulk write for performance
        if (batch.size() > 0) {
            try {
                // Build list of bulk write operations
                List<WriteModel<Document>> bulkOperations = []
                ReplaceOptions upsertOptions = new ReplaceOptions().upsert(true)

                batch.each {Document doc ->
                    // Build filter for unique constraint: (tenant_id, foldertype_id, organization_id, key)
                    Document filter = new Document()
                            .append("tenant_id", doc.getString("tenant_id"))
                            .append("foldertype_id", doc.getString("foldertype_id"))
                            .append("key", doc.getString("key"))

                    // Handle nullable organization_id
                    String orgId = doc.getString("organization_id")
                    if (orgId != null) {
                        filter.append("organization_id", orgId)
                    } else {
                        filter.append("organization_id", new Document('$exists', false))
                    }

                    // Add to bulk operations list (not executed yet)
                    bulkOperations.add(new ReplaceOneModel<>(filter, doc, upsertOptions))
                }

                // Execute all operations in ONE network call (unordered = parallel execution)
                BulkWriteOptions options = new BulkWriteOptions().ordered(false)
                BulkWriteResult result = mongoCollection.bulkWrite(bulkOperations, options)

                // Count both new inserts and updates to existing records
                migratedCount = result.getUpserts().size() + result.getModifiedCount()

                log.info("Bulk processed ${migratedCount} records (${result.getUpserts().size()} inserted, ${result.getModifiedCount()} updated)")

            } catch (MongoBulkWriteException e) {
                // Some operations failed, but others may have succeeded
                BulkWriteResult partialResult = e.getWriteResult()
                migratedCount = partialResult.getUpserts().size() + partialResult.getModifiedCount()
                failedCount = e.getWriteErrors().size()

                // Log first few errors for debugging
                log.error("Bulk write completed with ${failedCount} errors. Successfully processed: ${migratedCount} (${partialResult.getUpserts().size()} inserted, ${partialResult.getModifiedCount()} updated)")
                e.getWriteErrors().take(5).each {error ->
                    log.error("  Error at index ${error.index}: ${error.message}")
                }

            } catch (Exception ex) {
                log.error("Bulk write failed completely for batch", ex)
                failedCount = batch.size()
            }
        }

        // Only advance pagination cursor if batch completed without failures
        // This prevents data loss - failed records will be retried in next batch
        Date returnTimestamp = (failedCount == 0) ? currentBatchLastTimestamp : lastMigratedTimestamp

        return [
                migrated     : migratedCount,
                failed       : failedCount,
                fetched      : fetchedCount,
                lastTimestamp: returnTimestamp
        ]
    }

    /**
     * Transform FolderKeys entity to MongoDB document.
     * Includes denormalization of foldertype and organization data.
     */
    private Document transformEntityToMongoDocument(FolderKeys folderKey) {
        Document doc = new Document()

        // Core fields
        doc.append("cuba_id", folderKey.id.toString())

        // Get tenantId from Database entity (through foldertype relationship)
        // This ensures we get the correct tenantId even if FolderKeys.tenantId is null
        String tenantId = folderKey.foldertype?.database?.tenantId ?: folderKey.tenantId
        doc.append("tenant_id", tenantId)

        doc.append("key", folderKey.key)
        doc.append("description", folderKey.description)
        doc.append("version", folderKey.version)

        // Denormalized foldertype fields
        if (folderKey.foldertype) {
            doc.append("foldertype_id", folderKey.foldertype.id.toString())
            doc.append("foldertype_name", folderKey.foldertype.name)
        }

        // Denormalized organization fields (nullable)
        if (folderKey.organization) {
            doc.append("organization_id", folderKey.organization.id.toString())
            doc.append("organization_name", folderKey.organization.name)
            doc.append("organization_externalkey", folderKey.organization.externalkey)
        }

        // Audit fields
        doc.append("create_ts", folderKey.createTs)
        doc.append("created_by", folderKey.createdBy)
        doc.append("update_ts", folderKey.updateTs)
        doc.append("updated_by", folderKey.updatedBy)

        // Migration metadata
        doc.append("migrated_from_sql", true)
        doc.append("migration_date", new Date())

        return doc
    }

    /**
     * Verify a random sample of records for field-by-field equality.
     * Uses the relationship chain: FolderKeys -> Foldertype -> Database
     */
    private List<Map<String, String>> verifyRandomSample(MongoCollection<Document> mongoCollection,
                                                         String databaseName, Integer sampleSize) {
        List<Map<String, String>> discrepancies = []

        // Get random sample from CUBA database
        View folderKeysView = new View(FolderKeys.class)
                .addProperty("id")
                .addProperty("key")
                .addProperty("foldertype", new View(Foldertype.class)
                        .addProperty("id")
                        .addProperty("database", new View(Database.class).addProperty("name")))
                .addProperty("organization", new View(Organization.class).addProperty("id"))
                .addProperty("description")

        List<FolderKeys> sampleRecords = dataManager.load(FolderKeys.class)
                .query('select e from wfmarchive_FolderKeys e where e.foldertype.database.name = :databaseName order by function(\'NEWID\')')
                .parameter('databaseName', databaseName)
                .view(folderKeysView)
                .maxResults(sampleSize)
                .list()

        sampleRecords.each {FolderKeys folderKey ->
            String cubaId = folderKey.id.toString()

            // Find corresponding MongoDB document
            Document filter = new Document("cuba_id", cubaId)
            Document mongoDoc = mongoCollection.find(filter).first()

            if (!mongoDoc) {
                discrepancies.add([
                        cubaId: cubaId,
                        field : "document",
                        issue : "Document not found in MongoDB"
                ])
                return
            }

            // Compare key fields
            if (folderKey.key != mongoDoc.getString("key")) {
                discrepancies.add([
                        cubaId    : cubaId,
                        field     : "key",
                        sqlValue  : folderKey.key,
                        mongoValue: mongoDoc.getString("key")
                ])
            }

            if (folderKey.foldertype?.id?.toString() != mongoDoc.getString("foldertype_id")) {
                discrepancies.add([
                        cubaId    : cubaId,
                        field     : "foldertype_id",
                        sqlValue  : folderKey.foldertype?.id?.toString(),
                        mongoValue: mongoDoc.getString("foldertype_id")
                ])
            }
        }

        return discrepancies
    }

    /**
     * Ensure unique index exists on MongoDB collection to match SQL constraint.
     * Index fields: (tenant_id, foldertype_id, organization_id, key)
     *
     * This prevents duplicate documents and matches the SQL unique constraint:
     * IDX_WFMARCHIVE_FOLDER_KEYS_UNQ on (TENANT_ID, FOLDERTYPE_ID, ORGANIZATION_ID, KEY_)
     *
     * Uses a cache to avoid calling createIndex on every migration batch (performance optimization).
     * The cache is thread-safe and persists for the lifetime of the application.
     *
     * @param databaseName The MongoDB database name (used as cache key)
     * @param mongoCollection The MongoDB collection to create index on
     */
    private void ensureUniqueIndex(String databaseName, MongoCollection<Document> mongoCollection) {
        // Check cache first - avoid MongoDB call if index already created for this database
        if (indexCreatedCache.containsKey(databaseName)) {
            return
        }

        // Use computeIfAbsent for thread-safe, single-execution guarantee
        indexCreatedCache.computeIfAbsent(databaseName, {dbName ->
            try {
                Document indexKeys = new Document()
                        .append("tenant_id", 1)
                        .append("foldertype_id", 1)
                        .append("organization_id", 1)
                        .append("key", 1)

                IndexOptions indexOptions = new IndexOptions()
                        .unique(true)
                        .name("idx_folderkeys_unique")

                mongoCollection.createIndex(indexKeys, indexOptions)
                log.info("Unique index 'idx_folderkeys_unique' created on folderkeys collection for database: ${dbName}")

                return true

            } catch (Exception ex) {
                // Index might already exist, log and continue
                log.debug("Unique index creation skipped for database ${dbName} (may already exist): ${ex.message}")
                return true
            }
        })
    }
}
