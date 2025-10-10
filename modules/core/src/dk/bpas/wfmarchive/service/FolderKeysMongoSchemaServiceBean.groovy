package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.mongodb.MongoCommandException
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes
import dk.bpas.wfmarchive.entity.Database
import groovy.util.logging.Slf4j
import org.bson.Document
import org.springframework.stereotype.Service

import javax.inject.Inject

/**
 * Implementation of FolderKeysMongoSchemaService.
 * Manages MongoDB schema and infrastructure for FolderKeys migration.
 *
 * This service handles:
 * - Collection creation in database-per-archive pattern
 * - Index creation with background build option
 * - Schema validation across all archives
 *
 * Document Schema:
 * {
 *   _id: ObjectId("..."),                    // MongoDB generated ID
 *   cuba_id: "uuid-string",                  // Original CUBA UUID for backwards compatibility
 *   foldertype_id: "uuid-string",            // Reference to Foldertype entity
 *   foldertype_name: "string",               // Denormalized for query efficiency
 *   organization_id: "uuid-string",          // Optional, reference to Organization
 *   organization_name: "string",             // Denormalized, optional
 *   organization_externalkey: "string",      // Denormalized, optional
 *   key: "string",                           // The folder key value
 *   description: "string",                   // Optional description
 *   version: 1,                              // Optimistic locking version
 *   create_ts: ISODate("..."),              // Creation timestamp
 *   created_by: "string",                    // Creator username
 *   update_ts: ISODate("..."),              // Update timestamp
 *   updated_by: "string",                    // Updater username
 *   migrated_from_sql: true,                 // Migration tracking flag
 *   migration_date: ISODate("...")           // When record was migrated
 * }
 */
@Service(FolderKeysMongoSchemaService.NAME)
@Slf4j
class FolderKeysMongoSchemaServiceBean implements FolderKeysMongoSchemaService {

    private static final String COLLECTION_NAME = "folderkeys"

    // Index names
    private static final String INDEX_PRIMARY_LOOKUP = "primaryLookup"
    private static final String INDEX_SEARCH = "search"
    private static final String INDEX_ORGANIZATION = "organization"
    private static final String INDEX_CUBA_ID = "cubaId"
    private static final String INDEX_MIGRATION_STATUS = "migrationStatus"

    @Inject
    MongoService mongoService

    @Inject
    DataManager dataManager

    @Override
    boolean createCollection(String databaseName) {
        validateDatabaseName(databaseName)

        try {
            log.info("Creating folderkeys collection for database: ${databaseName}")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)

            // Check if collection already exists
            if (collectionExists(databaseName)) {
                log.info("Collection 'folderkeys' already exists in database: ${databaseName}")
                return true
            }

            // Create collection
            mongoDatabase.createCollection(COLLECTION_NAME)
            log.info("Successfully created folderkeys collection for database: ${databaseName}")

            return true

        } catch (RuntimeException ex) {
            log.error("Failed to create folderkeys collection for database: ${databaseName}", ex)
            throw new RuntimeException("Failed to create collection for database ${databaseName}: ${ex.message}", ex)
        }
    }

    @Override
    boolean createIndexes(String databaseName) {
        validateDatabaseName(databaseName)

        try {
            log.info("Creating all indexes for folderkeys collection in database: ${databaseName}")

            // Ensure collection exists
            if (!collectionExists(databaseName)) {
                createCollection(databaseName)
            }

            // Create all required indexes
            boolean success = true
            success &= createIndex(databaseName, INDEX_PRIMARY_LOOKUP)
            success &= createIndex(databaseName, INDEX_SEARCH)
            success &= createIndex(databaseName, INDEX_ORGANIZATION)
            success &= createIndex(databaseName, INDEX_CUBA_ID)
            success &= createIndex(databaseName, INDEX_MIGRATION_STATUS)

            if (success) {
                log.info("Successfully created all indexes for database: ${databaseName}")
            } else {
                log.warn("Some indexes failed to create for database: ${databaseName}")
            }

            return success

        } catch (RuntimeException ex) {
            log.error("Failed to create indexes for database: ${databaseName}", ex)
            throw new RuntimeException("Failed to create indexes for database ${databaseName}: ${ex.message}", ex)
        }
    }

    @Override
    boolean createIndex(String databaseName, String indexName) {
        validateDatabaseName(databaseName)

        if (!isValidIndexName(indexName)) {
            throw new IllegalArgumentException("Invalid index name: ${indexName}. Valid names are: ${getValidIndexNames()}")
        }

        try {
            log.info("Creating index '${indexName}' for database: ${databaseName}")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

            switch (indexName) {
                case INDEX_PRIMARY_LOOKUP:
                    createPrimaryLookupIndex(mongoCollection)
                    break
                case INDEX_SEARCH:
                    createSearchIndex(mongoCollection)
                    break
                case INDEX_ORGANIZATION:
                    createOrganizationIndex(mongoCollection)
                    break
                case INDEX_CUBA_ID:
                    createCubaIdIndex(mongoCollection)
                    break
                case INDEX_MIGRATION_STATUS:
                    createMigrationStatusIndex(mongoCollection)
                    break
            }

            log.info("Successfully created index '${indexName}' for database: ${databaseName}")
            return true

        } catch (MongoCommandException ex) {
            if (ex.message?.contains("already exists") || ex.errorCode == 85) {
                log.warn("Index '${indexName}' already exists for database: ${databaseName}")
                return true
            } else {
                log.error("Failed to create index '${indexName}' for database: ${databaseName}", ex)
                throw new RuntimeException("Failed to create index ${indexName}: ${ex.message}", ex)
            }
        } catch (RuntimeException ex) {
            log.error("Failed to create index '${indexName}' for database: ${databaseName}", ex)
            throw new RuntimeException("Failed to create index ${indexName}: ${ex.message}", ex)
        }
    }

    @Override
    boolean validateIndexes(String databaseName) {
        validateDatabaseName(databaseName)

        try {
            log.debug("Validating indexes for database: ${databaseName}")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

            // Get list of existing indexes
            List<String> existingIndexes = mongoCollection.listIndexes()
                    .into(new ArrayList<Document>())
                    .collect { it.getString("name") }

            // Check if all required indexes exist
            List<String> requiredIndexes = getValidIndexNames()
            boolean allExist = requiredIndexes.every { existingIndexes.contains(it) }

            if (allExist) {
                log.debug("All required indexes exist for database: ${databaseName}")
            } else {
                List<String> missingIndexes = requiredIndexes.findAll { !existingIndexes.contains(it) }
                log.warn("Missing indexes for database ${databaseName}: ${missingIndexes}")
            }

            return allExist

        } catch (RuntimeException ex) {
            log.error("Failed to validate indexes for database: ${databaseName}", ex)
            return false
        }
    }

    @Override
    boolean dropAllIndexes(String databaseName) {
        validateDatabaseName(databaseName)

        try {
            log.info("Dropping all indexes for database: ${databaseName}")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
            MongoCollection<Document> mongoCollection = mongoDatabase.getCollection(COLLECTION_NAME)

            // Drop all indexes except _id
            mongoCollection.dropIndexes()

            log.info("Successfully dropped all indexes for database: ${databaseName}")
            return true

        } catch (RuntimeException ex) {
            log.error("Failed to drop indexes for database: ${databaseName}", ex)
            throw new RuntimeException("Failed to drop indexes for database ${databaseName}: ${ex.message}", ex)
        }
    }

    @Override
    boolean collectionExists(String databaseName) {
        validateDatabaseName(databaseName)

        try {
            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
            List<String> collectionNames = mongoDatabase.listCollectionNames().into(new ArrayList<String>())
            return collectionNames.contains(COLLECTION_NAME)
        } catch (RuntimeException ex) {
            log.error("Failed to check collection existence for database: ${databaseName}", ex)
            return false
        }
    }

    @Override
    Map<String, Boolean> setupAllDatabases() {
        log.info("Setting up folderkeys collections and indexes for all databases")

        Map<String, Boolean> results = [:]

        try {
            // Get all enabled databases
            List<Database> databases = dataManager.load(Database.class).list()

            databases.each { database ->
                try {
                    log.info("Setting up database: ${database.name}")

                    // Create collection
                    boolean collectionCreated = createCollection(database.name)

                    // Create indexes
                    boolean indexesCreated = createIndexes(database.name)

                    results[database.name] = collectionCreated && indexesCreated

                } catch (RuntimeException ex) {
                    log.error("Failed to setup database: ${database.name}", ex)
                    results[database.name] = false
                }
            }

            log.info("Completed setup for ${results.size()} databases. Successful: ${results.count { it.value }}")

        } catch (RuntimeException ex) {
            log.error("Failed to setup all databases", ex)
        }

        return results
    }

    @Override
    Map<String, Boolean> validateAllDatabases() {
        log.info("Validating folderkeys infrastructure for all databases")

        Map<String, Boolean> results = [:]

        try {
            // Get all enabled databases
            List<Database> databases = dataManager.load(Database.class).list()

            databases.each { database ->
                try {
                    log.debug("Validating database: ${database.name}")

                    boolean collectionExists = collectionExists(database.name)
                    boolean indexesValid = validateIndexes(database.name)

                    results[database.name] = collectionExists && indexesValid

                } catch (RuntimeException ex) {
                    log.error("Failed to validate database: ${database.name}", ex)
                    results[database.name] = false
                }
            }

            log.info("Completed validation for ${results.size()} databases. Valid: ${results.count { it.value }}")

        } catch (RuntimeException ex) {
            log.error("Failed to validate all databases", ex)
        }

        return results
    }

    // ========== Private Helper Methods ==========

    /**
     * Creates the Primary Lookup Index: (foldertype_id, key) - compound ascending
     * Purpose: Fast lookup by foldertype and key
     */
    private void createPrimaryLookupIndex(MongoCollection<Document> collection) {
        collection.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("foldertype_id"),
                        Indexes.ascending("key")
                ),
                new IndexOptions()
                        .name(INDEX_PRIMARY_LOOKUP)
                        .background(true)
        )
    }

    /**
     * Creates the Search Index: (foldertype_id, key, description)
     * Purpose: Support LIKE pattern matching on key and description
     */
    private void createSearchIndex(MongoCollection<Document> collection) {
        collection.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("foldertype_id"),
                        Indexes.ascending("key"),
                        Indexes.ascending("description")
                ),
                new IndexOptions()
                        .name(INDEX_SEARCH)
                        .background(true)
        )
    }

    /**
     * Creates the Organization Index: (foldertype_id, organization_id, key)
     * Purpose: Queries filtered by organization
     * Sparse: organization_id is optional
     */
    private void createOrganizationIndex(MongoCollection<Document> collection) {
        collection.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("foldertype_id"),
                        Indexes.ascending("organization_id"),
                        Indexes.ascending("key")
                ),
                new IndexOptions()
                        .name(INDEX_ORGANIZATION)
                        .background(true)
                        .sparse(true)
        )
    }

    /**
     * Creates the CUBA UUID Index: (cuba_id) - unique
     * Purpose: Lookup by original CUBA entity ID for compatibility
     */
    private void createCubaIdIndex(MongoCollection<Document> collection) {
        collection.createIndex(
                Indexes.ascending("cuba_id"),
                new IndexOptions()
                        .name(INDEX_CUBA_ID)
                        .background(true)
                        .unique(true)
        )
    }

    /**
     * Creates the Migration Status Index: (migrated_from_sql)
     * Purpose: Track migration progress
     * Partial filter: only migrated records
     */
    private void createMigrationStatusIndex(MongoCollection<Document> collection) {
        collection.createIndex(
                Indexes.ascending("migrated_from_sql"),
                new IndexOptions()
                        .name(INDEX_MIGRATION_STATUS)
                        .background(true)
                        .partialFilterExpression(new Document("migrated_from_sql", new Document('$exists', true)))
        )
    }

    /**
     * Validates database name is not null or empty
     */
    private void validateDatabaseName(String databaseName) {
        if (databaseName == null || databaseName.trim().isEmpty()) {
            throw new IllegalArgumentException("Database name cannot be null or empty")
        }
    }

    /**
     * Checks if the given index name is valid
     */
    private boolean isValidIndexName(String indexName) {
        return getValidIndexNames().contains(indexName)
    }

    /**
     * Returns list of valid index names
     */
    private List<String> getValidIndexNames() {
        return [
                INDEX_PRIMARY_LOOKUP,
                INDEX_SEARCH,
                INDEX_ORGANIZATION,
                INDEX_CUBA_ID,
                INDEX_MIGRATION_STATUS
        ]
    }
}
