package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.security.app.Authentication
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import com.mongodb.client.model.Filters
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.ReplaceOptions
import com.mongodb.client.model.Sorts
import dk.bpas.wfmarchive.config.FolderKeysMigrationConfig
import dk.bpas.wfmarchive.config.ReadSource
import dk.bpas.wfmarchive.config.WriteMode
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.Organization
import groovy.sql.Sql
import groovy.util.logging.Slf4j
import org.bson.Document
import org.bson.conversions.Bson
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern

@Slf4j
@Service(FolderKeysService.NAME)
public class FolderKeysServiceBean implements FolderKeysService {

    private static final String COLLECTION_NAME = "folderkeys"

    // Cache to track which databases have unique index created (performance optimization)
    private static final ConcurrentHashMap<String, Boolean> indexCreatedCache = new ConcurrentHashMap<>()

    @Inject
    protected Authentication authentication

    @Inject
    private Persistence persistence

    @Inject
    private Metadata metadata

    @Inject
    DataManager dataManager

    @Inject
    private FolderKeysMigrationConfig migrationConfig

    @Inject
    private MongoService mongoService

    /**
     * Main method to retrieve folder keys.
     * Routes to either SQL or MongoDB based on configuration.
     * Note: @Cacheable annotation has been removed as per spec requirements
     */
    @Override
    public List<KeyValueEntity> getFolderKeys(String tenantId, Foldertype foldertype, int offset, int pageSize, String keyField, String descField) {
        // Determine read source from configuration
        ReadSource readSource = migrationConfig.getReadSource()

        if (readSource == ReadSource.MONGODB) {
            log.debug("Reading FolderKeys from MongoDB for tenant: ${tenantId}")
            return getFolderKeysFromMongo(tenantId, foldertype, offset, pageSize, keyField, descField)
        } else {
            log.debug("Reading FolderKeys from SQL Server for tenant: ${tenantId}")
            return getFolderKeysFromSQL(tenantId, foldertype, offset, pageSize, keyField, descField)
        }
    }

    /**
     * Get folder keys from SQL Server (original implementation)
     */
    private List<KeyValueEntity> getFolderKeysFromSQL(String tenantId, Foldertype foldertype, int offset, int pageSize, String keyField, String descField) {
        authentication.begin()
        Transaction tx = persistence.createTransaction()

        if (!keyField) {
            keyField = ""
        }
        if (!descField) {
            descField = ""
        }

        try {
            EntityManager em = persistence.getEntityManager()
            def connection = em.getConnection()
            def sql = Sql.newInstance(connection)

            String selectSql = ""

            if (!keyField?.isEmpty() && descField?.isEmpty()) {
                selectSql = "SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION, ORGANIZATION_ID FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}' AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' AND K.KEY_ LIKE '%${keyField}%' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY"
            } else if (keyField?.isEmpty() && !descField?.isEmpty()) {
                selectSql = "SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION, ORGANIZATION_ID FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}'  AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' AND K.DESCRIPTION LIKE '%${descField}%' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY"
            } else {
                selectSql = "SELECT TENANT_ID, FOLDERTYPE_ID, KEY_, DESCRIPTION, ORGANIZATION_ID FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}' AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_ OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY"
            }

            List<KeyValueEntity> keyValueEntityList = []

            log.debug(selectSql)

            sql.eachRow(selectSql) { row ->
                KeyValueEntity keyValueEntity = metadata.create(KeyValueEntity.class)

                if (row.getString("KEY_")) {
                    keyValueEntity.setValue("key", row.KEY_)
                }

                if (row.getString("DESCRIPTION")) {
                    keyValueEntity.setValue("description", row.DESCRIPTION)
                }

                if (row.getString("ORGANIZATION_ID")) {
                    if (row.ORGANIZATION_ID) {
                        def orga = getOrganizationName(tenantId, foldertype.database.name, UUID.fromString(row.ORGANIZATION_ID))
                        keyValueEntity.setValue("organization", orga.name)
                        keyValueEntity.setValue("externalkey", orga.externalkey)
                    }
                }

                keyValueEntityList.add(keyValueEntity)
            }

            return keyValueEntityList
        } finally {
            tx.end()
            authentication.end()
        }
    }

    /**
     * Get folder keys from MongoDB
     */
    private List<KeyValueEntity> getFolderKeysFromMongo(String tenantId, Foldertype foldertype, int offset, int pageSize, String keyField, String descField) {
        try {
            // Get database name from Foldertype -> Database relationship
            String databaseName = foldertype.database.name
            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

            // Build MongoDB filter (includes tenantId filter)
            Document filter = buildMongoFilter(tenantId, foldertype, keyField, descField)

            // Build sort document
            Document sort = new Document()
                .append("foldertype_id", 1)
                .append("key", 1)

            // Execute query with pagination
            MongoCursor<Document> iterator = mongoCollection
                .find(filter)
                .sort(sort)
                .skip(offset)
                .limit(pageSize)
                .iterator()

            List<KeyValueEntity> keyValueEntityList = []

            try {
                while (iterator.hasNext()) {
                    Document doc = iterator.next()
                    KeyValueEntity keyValueEntity = transformMongoDocumentToKeyValueEntity(doc)
                    keyValueEntityList.add(keyValueEntity)
                }
            } finally {
                iterator.close()
            }

            return keyValueEntityList
        } catch (Exception ex) {
            log.error("Error reading FolderKeys from MongoDB", ex)
            // Fallback to SQL on MongoDB error (optional safety net)
            log.warn("Falling back to SQL Server due to MongoDB error")
            return getFolderKeysFromSQL(tenantId, foldertype, offset, pageSize, keyField, descField)
        }
    }

    /**
     * Build MongoDB filter from SQL-like parameters
     */
    private Document buildMongoFilter(String tenantId, Foldertype foldertype, String keyField, String descField) {
        Document filter = new Document()

        // Filter by tenant_id (matches SQL WHERE clause)
        filter.append("tenant_id", tenantId)

        // Filter by foldertype_id
        filter.append("foldertype_id", foldertype.getId().toString())

        // Translate SQL LIKE patterns to MongoDB regex
        if (keyField && !keyField.isEmpty()) {
            Pattern keyPattern = translateLikeToRegex(keyField)
            filter.append("key", keyPattern)
        }

        if (descField && !descField.isEmpty()) {
            Pattern descPattern = translateLikeToRegex(descField)
            filter.append("description", descPattern)
        }

        return filter
    }

    /**
     * Translate SQL LIKE pattern to MongoDB regex Pattern
     */
    private Pattern translateLikeToRegex(String likePattern) {
        // Convert SQL LIKE wildcards to regex
        String regexPattern = likePattern
            .replace("%", ".*")  // % matches any sequence of characters
            .replace("_", ".")   // _ matches any single character

        // Case insensitive matching (like SQL Server default collation)
        return Pattern.compile(regexPattern, Pattern.CASE_INSENSITIVE)
    }

    /**
     * Transform MongoDB Document to KeyValueEntity
     */
    private KeyValueEntity transformMongoDocumentToKeyValueEntity(Document doc) {
        KeyValueEntity keyValueEntity = metadata.create(KeyValueEntity.class)

        // Map fields from MongoDB document
        String key = doc.getString("key")
        if (key != null) {
            keyValueEntity.setValue("key", key)
        }

        String description = doc.getString("description")
        if (description != null) {
            keyValueEntity.setValue("description", description)
        }

        // Use denormalized organization data from MongoDB
        String orgName = doc.getString("organization_name")
        if (orgName != null) {
            keyValueEntity.setValue("organization", orgName)
        }

        String orgExternalKey = doc.getString("organization_externalkey")
        if (orgExternalKey != null) {
            keyValueEntity.setValue("externalkey", orgExternalKey)
        }

        return keyValueEntity
    }

    @Override
    // @Cacheable annotation removed as per spec requirements
    public Organization getOrganizationName(String tenant, String database, UUID id) {
        Organization organization = dataManager.load(Organization.class)
                .query('select e from wfmarchive_Organization e where e.id = :id and e.tenantId = :tenant and e.database.name = :database')
                .parameter("tenant", tenant)
                .parameter("database", database)
                .parameter("id", id)
                .view("organization-view")
                .one()

        return organization
    }

    /**
     * Get count of folder keys
     * Routes to either SQL or MongoDB based on configuration
     */
    @Override
    public Long getFolderKeysCount(String tenantId, Foldertype foldertype, String keyField, String descField) {
        // Determine read source from configuration
        ReadSource readSource = migrationConfig.getReadSource()

        if (readSource == ReadSource.MONGODB) {
            log.debug("Getting FolderKeys count from MongoDB for tenant: ${tenantId}")
            return getFolderKeysCountFromMongo(tenantId, foldertype, keyField, descField)
        } else {
            log.debug("Getting FolderKeys count from SQL Server for tenant: ${tenantId}")
            return getFolderKeysCountFromSQL(tenantId, foldertype, keyField, descField)
        }
    }

    /**
     * Get count from SQL Server (original implementation)
     */
    private Long getFolderKeysCountFromSQL(String tenantId, Foldertype foldertype, String keyField, String descField) {
        authentication.begin()
        Transaction tx = persistence.createTransaction()

        if (!keyField) {
            keyField = ""
        }
        if (!descField) {
            descField = ""
        }

        try {
            EntityManager em = persistence.getEntityManager()
            def connection = em.getConnection()
            def sql = Sql.newInstance(connection)

            String selectSql = ""

            if (!keyField?.isEmpty() && descField?.isEmpty()) {
                selectSql = "SELECT COUNT(*) as NUMBEROFROWS FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}' AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' AND K.KEY_ LIKE '%${keyField}%'"
            } else if (keyField?.isEmpty() && !descField?.isEmpty()) {
                selectSql = "SELECT COUNT(*) as NUMBEROFROWS FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}'  AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}' AND K.DESCRIPTION LIKE '%${descField}%'"
            } else {
                selectSql = "SELECT COUNT(*) as NUMBEROFROWS FROM WFMARCHIVE_FOLDER_KEYS K WHERE K.TENANT_ID = '${tenantId}' AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}'"
            }

            log.debug(selectSql)

            def countRows = sql.firstRow(selectSql)

            return countRows.NUMBEROFROWS as Long
        } finally {
            tx.end()
            authentication.end()
        }
    }

    /**
     * Get count from MongoDB
     */
    private Long getFolderKeysCountFromMongo(String tenantId, Foldertype foldertype, String keyField, String descField) {
        try {
            // Get database name from Foldertype -> Database relationship
            String databaseName = foldertype.database.name
            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

            // Build MongoDB filter (includes tenantId filter)
            Document filter = buildMongoFilter(tenantId, foldertype, keyField, descField)

            // Get count
            long count = mongoCollection.countDocuments(filter)

            return count
        } catch (Exception ex) {
            log.error("Error getting FolderKeys count from MongoDB", ex)
            // Fallback to SQL on MongoDB error
            log.warn("Falling back to SQL Server for count due to MongoDB error")
            return getFolderKeysCountFromSQL(tenantId, foldertype, keyField, descField)
        }
    }

    /**
     * Save a FolderKey entity with dual-write support
     */
    @Override
    void saveFolderKey(FolderKeys folderKey) {
        WriteMode writeMode = migrationConfig.getWriteMode()

        // Always write to SQL first when in SQL_ONLY or DUAL_WRITE mode
        if (writeMode == WriteMode.SQL_ONLY || writeMode == WriteMode.DUAL_WRITE) {
            try {
                log.debug("Writing FolderKey to SQL Server: ${folderKey.getKey()}")
                dataManager.commit(folderKey)
            } catch (Exception ex) {
                log.error("Error writing FolderKey to SQL Server", ex)
                throw ex // Propagate SQL errors
            }
        }

        // Write to MongoDB when in DUAL_WRITE or MONGODB_ONLY mode
        if (writeMode == WriteMode.DUAL_WRITE || writeMode == WriteMode.MONGODB_ONLY) {
            try {
                log.debug("Writing FolderKey to MongoDB: ${folderKey.getKey()}")

                // Ensure relationships are loaded before writing to MongoDB
                // This is critical when WriteMode is MONGODB_ONLY and entity wasn't committed to SQL
                FolderKeys loadedFolderKey = ensureRelationshipsLoaded(folderKey)

                saveFolderKeyToMongo(loadedFolderKey)
            } catch (Exception ex) {
                log.error("Error writing FolderKey to MongoDB", ex)
                // Don't propagate MongoDB errors in dual-write mode (SQL is source of truth)
                if (writeMode == WriteMode.MONGODB_ONLY) {
                    throw ex
                }
            }
        }
    }

    /**
     * Ensure FolderKeys entity has all necessary relationships loaded for MongoDB operations.
     * This is critical when WriteMode is MONGODB_ONLY and the entity wasn't committed to SQL.
     *
     * @param folderKey The FolderKeys entity (may be detached)
     * @return FolderKeys entity with relationships loaded
     */
    private FolderKeys ensureRelationshipsLoaded(FolderKeys folderKey) {
        try {
            // Try to access the database relationship - will throw if detached
            String testAccess = folderKey.getFoldertype()?.getDatabase()?.getName()
            // If we get here, relationships are already loaded
            return folderKey
        } catch (IllegalStateException ex) {
            // Relationships not loaded - need to reload foldertype with database
            log.debug("Reloading foldertype relationships for FolderKey: ${folderKey.getKey()}")

            // Reload the Foldertype with its Database relationship
            Foldertype reloadedFoldertype = dataManager.load(Foldertype.class)
                    .id(folderKey.getFoldertype().getId())
                    .view(new com.haulmont.cuba.core.global.View(Foldertype.class)
                            .addProperty("id")
                            .addProperty("name")
                            .addProperty("database", new com.haulmont.cuba.core.global.View(dk.bpas.wfmarchive.entity.Database.class)
                                    .addProperty("name")
                                    .addProperty("tenantId")))
                    .one()

            // Set the reloaded foldertype on the entity
            folderKey.setFoldertype(reloadedFoldertype)

            // Reload organization if present
            if (folderKey.getOrganization() != null) {
                try {
                    String orgTestAccess = folderKey.getOrganization().getName()
                } catch (IllegalStateException orgEx) {
                    Organization reloadedOrganization = dataManager.load(Organization.class)
                            .id(folderKey.getOrganization().getId())
                            .view(new com.haulmont.cuba.core.global.View(Organization.class)
                                    .addProperty("id")
                                    .addProperty("name")
                                    .addProperty("externalkey"))
                            .one()
                    folderKey.setOrganization(reloadedOrganization)
                }
            }

            return folderKey
        }
    }

    /**
     * Save FolderKey to MongoDB using upsert to enforce uniqueness
     */
    private void saveFolderKeyToMongo(FolderKeys folderKey) {
        // Get database name from Foldertype -> Database relationship
        String databaseName = folderKey.getFoldertype().getDatabase().getName()
        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

        // Ensure unique index exists (cached per database for performance)
        ensureUniqueIndex(databaseName, mongoCollection)

        Document doc = transformFolderKeyToMongoDocument(folderKey)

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

        // Upsert: insert if not exists, replace if exists
        ReplaceOptions upsertOptions = new ReplaceOptions().upsert(true)
        mongoCollection.replaceOne(filter, doc, upsertOptions)
    }

    /**
     * Update a FolderKey entity with dual-write support
     */
    @Override
    void updateFolderKey(FolderKeys folderKey) {
        // Use the same logic as save
        saveFolderKey(folderKey)
    }

    /**
     * Delete a FolderKey entity with dual-write support
     */
    @Override
    void deleteFolderKey(FolderKeys folderKey) {
        WriteMode writeMode = migrationConfig.getWriteMode()

        // Delete from SQL when in SQL_ONLY or DUAL_WRITE mode
        if (writeMode == WriteMode.SQL_ONLY || writeMode == WriteMode.DUAL_WRITE) {
            try {
                log.debug("Deleting FolderKey from SQL Server: ${folderKey.getKey()}")
                dataManager.remove(folderKey)
            } catch (Exception ex) {
                log.error("Error deleting FolderKey from SQL Server", ex)
                throw ex
            }
        }

        // Delete from MongoDB when in DUAL_WRITE or MONGODB_ONLY mode
        if (writeMode == WriteMode.DUAL_WRITE || writeMode == WriteMode.MONGODB_ONLY) {
            try {
                log.debug("Deleting FolderKey from MongoDB: ${folderKey.getKey()}")

                // Ensure relationships are loaded before deleting from MongoDB
                FolderKeys loadedFolderKey = ensureRelationshipsLoaded(folderKey)

                deleteFolderKeyFromMongo(loadedFolderKey)
            } catch (Exception ex) {
                log.error("Error deleting FolderKey from MongoDB", ex)
                // Don't propagate MongoDB errors in dual-write mode
                if (writeMode == WriteMode.MONGODB_ONLY) {
                    throw ex
                }
            }
        }
    }

    /**
     * Delete FolderKey from MongoDB
     */
    private void deleteFolderKeyFromMongo(FolderKeys folderKey) {
        // Get database name from Foldertype -> Database relationship
        String databaseName = folderKey.getFoldertype().getDatabase().getName()
        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
        MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

        Document filter = new Document("cuba_id", folderKey.getId().toString())
        mongoCollection.deleteOne(filter)
    }

    /**
     * Delete all FolderKeys for a specific tenant and database with dual-write support.
     * Used by rebuild operations to clear all FolderKeys before regenerating them.
     *
     * @param tenantId The tenant ID to filter by
     * @param databaseName The database name to filter by
     */
    @Override
    void deleteAllFolderKeys(String tenantId, String databaseName) {
        WriteMode writeMode = migrationConfig.getWriteMode()

        // Delete from SQL when in SQL_ONLY or DUAL_WRITE mode
        if (writeMode == WriteMode.SQL_ONLY || writeMode == WriteMode.DUAL_WRITE) {
            try {
                log.info("Deleting all FolderKeys from SQL Server for tenant: ${tenantId}, database: ${databaseName}")

                Transaction tx = persistence.createTransaction()
                try {
                    EntityManager em = persistence.getEntityManager()

                    // Find the Database entity to use in the query
                    dk.bpas.wfmarchive.entity.Database database = dataManager.load(dk.bpas.wfmarchive.entity.Database.class)
                            .query("select e from wfmarchive_Database e where e.tenantId = :tenant and e.name = :db")
                            .parameter("tenant", tenantId)
                            .parameter("db", databaseName)
                            .one()

                    // Execute JPQL delete query
                    javax.persistence.Query query = em.createQuery(
                            "delete from wfmarchive_FolderKeys e where e.tenantId = :tenant and e.foldertype.database = :db"
                    )
                    query.setParameter("tenant", tenantId)
                    query.setParameter("db", database)
                    int deletedCount = query.executeUpdate()

                    tx.commit()
                    log.info("Deleted ${deletedCount} FolderKeys from SQL Server")
                } finally {
                    tx.end()
                }
            } catch (Exception ex) {
                log.error("Error deleting all FolderKeys from SQL Server", ex)
                throw ex
            }
        }

        // Delete from MongoDB when in DUAL_WRITE or MONGODB_ONLY mode
        if (writeMode == WriteMode.DUAL_WRITE || writeMode == WriteMode.MONGODB_ONLY) {
            try {
                log.info("Deleting all FolderKeys from MongoDB for tenant: ${tenantId}, database: ${databaseName}")

                MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
                MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

                // Build filter for tenant_id
                Document filter = new Document("tenant_id", tenantId)

                // Delete all matching documents
                com.mongodb.client.result.DeleteResult deleteResult = mongoCollection.deleteMany(filter)
                long deletedCount = deleteResult.getDeletedCount()

                log.info("Deleted ${deletedCount} FolderKeys from MongoDB")
            } catch (Exception ex) {
                log.error("Error deleting all FolderKeys from MongoDB", ex)
                // Don't propagate MongoDB errors in dual-write mode
                if (writeMode == WriteMode.MONGODB_ONLY) {
                    throw ex
                }
            }
        }
    }

    /**
     * Transform FolderKeys entity to MongoDB Document
     */
    private Document transformFolderKeyToMongoDocument(FolderKeys folderKey) {
        Document doc = new Document()

        // Map CUBA UUID
        doc.append("cuba_id", folderKey.getId().toString())

        // Get tenantId from Database entity (through foldertype relationship)
        // This ensures we get the correct tenantId even if FolderKeys.tenantId is null
        String tenantId = folderKey.getFoldertype()?.getDatabase()?.getTenantId() ?: folderKey.getTenantId()
        doc.append("tenant_id", tenantId)

        // Map core fields
        doc.append("foldertype_id", folderKey.getFoldertype().getId().toString())
        doc.append("key", folderKey.getKey())
        doc.append("description", folderKey.getDescription())
        doc.append("version", folderKey.getVersion())

        // Denormalize foldertype data
        doc.append("foldertype_name", folderKey.getFoldertype().getName())

        // Denormalize organization data (if present)
        if (folderKey.getOrganization() != null) {
            doc.append("organization_id", folderKey.getOrganization().getId().toString())
            doc.append("organization_name", folderKey.getOrganization().getName())
            doc.append("organization_externalkey", folderKey.getOrganization().getExternalkey())
        }

        // Map audit fields
        doc.append("create_ts", folderKey.getCreateTs())
        doc.append("created_by", folderKey.getCreatedBy())
        doc.append("update_ts", folderKey.getUpdateTs() ?: new Date())
        doc.append("updated_by", folderKey.getUpdatedBy() ?: folderKey.getCreatedBy())

        // Add metadata for tracking (not from migration)
        doc.append("migrated_from_sql", false)
        doc.append("last_modified_date", new Date())

        return doc
    }

    /**
     * Batch save operation for multiple FolderKeys
     */
    @Override
    void saveFolderKeysBatch(List<FolderKeys> folderKeys) {
        WriteMode writeMode = migrationConfig.getWriteMode()

        // SQL batch save
        if (writeMode == WriteMode.SQL_ONLY || writeMode == WriteMode.DUAL_WRITE) {
            try {
                log.debug("Batch writing ${folderKeys.size()} FolderKeys to SQL Server")
                dataManager.commit(folderKeys.toArray(new FolderKeys[0]))
            } catch (Exception ex) {
                log.error("Error batch writing FolderKeys to SQL Server", ex)
                throw ex
            }
        }

        // MongoDB batch save
        if (writeMode == WriteMode.DUAL_WRITE || writeMode == WriteMode.MONGODB_ONLY) {
            try {
                log.debug("Batch writing ${folderKeys.size()} FolderKeys to MongoDB")
                saveFolderKeysBatchToMongo(folderKeys)
            } catch (Exception ex) {
                log.error("Error batch writing FolderKeys to MongoDB", ex)
                if (writeMode == WriteMode.MONGODB_ONLY) {
                    throw ex
                }
            }
        }
    }

    /**
     * Batch save FolderKeys to MongoDB using upsert to enforce uniqueness
     */
    private void saveFolderKeysBatchToMongo(List<FolderKeys> folderKeys) {
        if (folderKeys.isEmpty()) return

        // Ensure all relationships are loaded for all entities
        List<FolderKeys> loadedFolderKeys = folderKeys.collect { ensureRelationshipsLoaded(it) }

        // Group by database name (from Foldertype -> Database relationship)
        Map<String, List<FolderKeys>> groupedByDatabase = loadedFolderKeys.groupBy {
            it.getFoldertype().getDatabase().getName()
        }

        groupedByDatabase.each { databaseName, databaseFolderKeys ->
            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

            // Ensure unique index exists (cached per database for performance)
            ensureUniqueIndex(databaseName, mongoCollection)

            // Upsert each document individually to handle duplicates
            ReplaceOptions upsertOptions = new ReplaceOptions().upsert(true)

            databaseFolderKeys.each { folderKey ->
                try {
                    Document doc = transformFolderKeyToMongoDocument(folderKey)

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

                    // Upsert: insert if not exists, replace if exists
                    mongoCollection.replaceOne(filter, doc, upsertOptions)

                } catch (Exception ex) {
                    log.error("Failed to upsert FolderKey with key: ${folderKey.getKey()}", ex)
                    // Continue with remaining records
                }
            }
        }
    }

    /**
     * Ensure unique index exists on MongoDB collection to match SQL constraint.
     * Index fields: (tenant_id, foldertype_id, organization_id, key)
     *
     * This prevents duplicate documents and matches the SQL unique constraint:
     * IDX_WFMARCHIVE_FOLDER_KEYS_UNQ on (TENANT_ID, FOLDERTYPE_ID, ORGANIZATION_ID, KEY_)
     *
     * Uses a cache to avoid calling createIndex on every write operation (performance optimization).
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
        indexCreatedCache.computeIfAbsent(databaseName, { dbName ->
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