package dk.bpas.wfmarchive.service

/**
 * Service for managing MongoDB schema and infrastructure for FolderKeys migration.
 * Handles collection creation, index management, and schema validation for the folderkeys collection.
 */
interface FolderKeysMongoSchemaService {

    String NAME = "wfmarchive_FolderKeysMongoSchemaService"

    /**
     * Creates the folderkeys collection in the specified MongoDB database.
     * Uses the database-per-archive pattern (no TENANT_ID in documents).
     *
     * @param databaseName The name of the MongoDB database (archive/tenant context)
     * @return true if collection was created or already exists, false otherwise
     * @throws RuntimeException if collection creation fails
     */
    boolean createCollection(String databaseName)

    /**
     * Creates all required indexes for the folderkeys collection in the specified database.
     * Indexes are created with background: true to avoid blocking production operations.
     *
     * Required indexes:
     * 1. Primary Lookup Index: (foldertype_id, key) - compound ascending
     * 2. Search Index: (foldertype_id, key, description) - for LIKE pattern matching
     * 3. Organization Index: (foldertype_id, organization_id, key) - sparse
     * 4. CUBA UUID Index: (cuba_id) - unique
     * 5. Migration Status Index: (migrated_from_sql) - partial filter
     *
     * @param databaseName The name of the MongoDB database
     * @return true if all indexes were created successfully
     * @throws RuntimeException if index creation fails
     */
    boolean createIndexes(String databaseName)

    /**
     * Creates a specific index by name in the folderkeys collection.
     *
     * @param databaseName The name of the MongoDB database
     * @param indexName The name of the index to create (primaryLookup, search, organization, cubaId, migrationStatus)
     * @return true if index was created or already exists
     * @throws RuntimeException if index creation fails
     */
    boolean createIndex(String databaseName, String indexName)

    /**
     * Validates that all required indexes exist in the folderkeys collection.
     *
     * @param databaseName The name of the MongoDB database
     * @return true if all required indexes exist, false otherwise
     */
    boolean validateIndexes(String databaseName)

    /**
     * Drops all indexes from the folderkeys collection (except _id).
     * Used for testing and reindexing scenarios.
     *
     * @param databaseName The name of the MongoDB database
     * @return true if indexes were dropped successfully
     * @throws RuntimeException if index drop fails
     */
    boolean dropAllIndexes(String databaseName)

    /**
     * Checks if the folderkeys collection exists in the specified database.
     *
     * @param databaseName The name of the MongoDB database
     * @return true if collection exists, false otherwise
     */
    boolean collectionExists(String databaseName)

    /**
     * Creates the folderkeys collection and all indexes for all enabled databases.
     * Iterates through all databases from the Database entity and sets up schema.
     *
     * @return Map of database name to success status
     */
    Map<String, Boolean> setupAllDatabases()

    /**
     * Validates the MongoDB infrastructure for all enabled databases.
     * Checks that collections and indexes exist in all databases.
     *
     * @return Map of database name to validation status
     */
    Map<String, Boolean> validateAllDatabases()
}
