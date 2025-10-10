# Specification: FolderKeys MongoDB Migration

## 1. Executive Summary

This specification details the migration of the FolderKeys entity from SQL Server to MongoDB, aiming to reduce database load by 50% and improve query performance by 50%. The migration involves 120 million records and will use a phased dual-write approach with batch processing of 10,000 records executed during nighttime maintenance windows. The migration is resumable and supports rollback capabilities.

**Business Value:**
- Reduce SQL Server load by 50%
- Improve FolderKeys query response times by 50%
- Align with existing architecture pattern of using MongoDB for high-volume data
- Scale horizontally with MongoDB's distributed architecture

**Technical Approach:**
- Phased migration with dual-write capability
- Batch processing with progress tracking
- Maintain existing service interfaces for compatibility
- Leverage existing MongoDB infrastructure and patterns

## 2. Current State Analysis

### 2.1 Current Architecture

**Entity Structure (SQL Server):**
- Entity: `FolderKeys` (Java class in `modules/global/src/dk/bpas/wfmarchive/entity/FolderKeys.java`)
- Table: `WFMARCHIVE_FOLDER_KEYS`
- Storage: SQL Server database
- Record Count: 120 million records
- Fields:
  - `id` (UUID, primary key)
  - `tenantId` (String, multi-tenant identifier)
  - `foldertype` (ManyToOne relationship to Foldertype entity)
  - `organization` (ManyToOne relationship to Organization entity, nullable)
  - `key` (String, required)
  - `description` (String, nullable)
  - `version` (Integer, optimistic locking)
  - `createTs`, `createdBy`, `updateTs`, `updatedBy` (audit fields)

**Indexes:**
- Unique compound index: `IDX_WFMARCHIVE_FOLDER_KEYS_UNQ` on (TENANT_ID, FOLDERTYPE_ID, ORGANIZATION_ID, KEY_)

**Current Service Layer:**
- Interface: `FolderKeysService` in `modules/global/src/dk/bpas/wfmarchive/service/FolderKeysService.groovy`
- Implementation: `FolderKeysServiceBean` in `modules/core/src/dk/bpas/wfmarchive/service/FolderKeysServiceBean.groovy`
- Key Methods:
  - `getFolderKeys(tenantId, foldertype, offset, pageSize, keyField, descField)`: Retrieves paginated FolderKeys with filtering
  - `getFolderKeysCount(tenantId, foldertype, keyField, descField)`: Returns count of matching records
  - `getOrganizationName(tenant, database, id)`: Resolves organization details

**Current Query Patterns:**
- Paginated queries with OFFSET/FETCH NEXT
- Filtering by tenantId and foldertype (required)
- Optional filtering by key field (LIKE pattern matching)
- Optional filtering by description field (LIKE pattern matching)
- Sorting by TENANT_ID, FOLDERTYPE_ID, KEY_
- Caching with Caffeine cache (annotation: `@Cacheable(value = "getFolderKeys")`)

**Current Usage Points:**
- `CopyDatabaseServiceBean.groovy`: Database copy operations
- `ArchiveCacheServiceBean.groovy`: Cache management
- `ArchiveServiceBean.groovy`: Archive operations
- `FolderKeysNoOrgBrowse.groovy`: UI browse screen
- `ExtProcessInstanceBrowse.groovy`: Process instance browsing
- `FoldertypedisplayBrowse.groovy`: Folder type display
- Role configurations: LocalAdministrator, TenantAdministrator, HiddenFolder, DisplayFolder, AnonymousRole

### 2.2 Current Performance Issues

- High SQL Server load from 120 million record queries
- Inefficient pagination with OFFSET/FETCH on large datasets
- SQL Server index maintenance overhead for 120 million records
- Caffeine cache pressure from frequent lookups
- Potential connection pool exhaustion during high-load scenarios

### 2.3 MongoDB Infrastructure (Already Available)

- MongoDB Java Driver 4.3.4 already integrated
- `MongoService` and `MongoServiceBean` provide established patterns
- Connection management via `MongoDBClientBean`
- Database-per-archive model already in use (database = archive/tenant context)
- Existing GridFS and document storage infrastructure
- Index creation patterns established in `MongoServiceBean.createIndex()`

## 3. Target Architecture

### 3.1 MongoDB Document Structure

**Collection Name:** `folderkeys`

**Document Schema:**
```javascript
{
  _id: ObjectId("..."),                    // MongoDB generated ID
  cuba_id: "uuid-string",                  // Original CUBA UUID for backwards compatibility
  foldertype_id: "uuid-string",            // Reference to Foldertype entity
  foldertype_name: "string",               // Denormalized for query efficiency
  organization_id: "uuid-string",          // Optional, reference to Organization
  organization_name: "string",             // Denormalized, optional
  organization_externalkey: "string",      // Denormalized, optional
  key: "string",                           // The folder key value
  description: "string",                   // Optional description
  version: 1,                              // Optimistic locking version
  create_ts: ISODate("..."),              // Creation timestamp
  created_by: "string",                    // Creator username
  update_ts: ISODate("..."),              // Update timestamp
  updated_by: "string",                    // Updater username
  migrated_from_sql: true,                 // Migration tracking flag
  migration_date: ISODate("...")           // When record was migrated
}
```

**Database Separation:**
- Each archive/tenant uses a separate MongoDB database
- No TENANT_ID field needed in documents (database name = archive/tenant context)
- Database naming follows existing pattern: archive/database name

### 3.2 MongoDB Indexes

Mirror SQL Server indexes but optimize for MongoDB query patterns:

1. **Primary Lookup Index:**
   - Fields: `(foldertype_id, key)`
   - Type: Compound ascending
   - Purpose: Fast lookup by foldertype and key
   - Options: Background build

2. **Search Index:**
   - Fields: `(foldertype_id, key, description)`
   - Type: Compound with text search capability
   - Purpose: Support LIKE pattern matching on key and description
   - Options: Background build

3. **Organization Index:**
   - Fields: `(foldertype_id, organization_id, key)`
   - Type: Compound ascending
   - Purpose: Queries filtered by organization
   - Options: Background build, sparse (organization_id is optional)

4. **CUBA UUID Index:**
   - Field: `cuba_id`
   - Type: Unique ascending
   - Purpose: Lookup by original CUBA entity ID for compatibility
   - Options: Background build, unique

5. **Migration Status Index:**
   - Field: `migrated_from_sql`
   - Type: Ascending
   - Purpose: Track migration progress
   - Options: Background build, partial filter (only migrated records)

### 3.3 Service Layer Architecture

**No Changes to Service Interface:**
- `FolderKeysService` interface remains unchanged
- All existing method signatures preserved
- Maintains backward compatibility with all consumers

**Implementation Strategy:**
- `FolderKeysServiceBean` will contain dual-read/write logic during migration
- Configuration flag to control read source (SQL vs MongoDB)
- Configuration flag to control write behavior (SQL only, dual-write, MongoDB only)
- Transparent to service consumers

**New Service for Migration:**
- Interface: `FolderKeysMigrationService`
- Implementation: `FolderKeysMigrationServiceBean`
- Methods:
  - `migrateByDatabase(database, batchSize, isResume)`: Migrate single database
  - `migrateAllDatabases(batchSize)`: Migrate all enabled databases
  - `getMigrationStatus(database)`: Check progress
  - `verifyMigration(database)`: Verify data integrity
  - `rollbackMigration(database)`: Rollback if needed

## 4. Migration Strategy

### 4.1 Migration Phases

**Phase 1: Preparation (Pre-Migration)**
1. Create MongoDB collections and indexes in all databases
2. Add configuration properties for migration control
3. Implement hybrid FolderKeysServiceBean with dual-write capability
4. Deploy hybrid service (writes to both, reads from SQL)
5. Verify dual-write functionality in staging environment

**Phase 2: Data Migration**
1. Enable dual-write mode in production (write to both SQL and MongoDB)
2. Execute batch migration process during nighttime windows
3. Migrate historical records in batches of 10,000
4. Track migration progress with resume capability
5. Verify data consistency after each batch

**Phase 3: Read Cutover**
1. Verify 100% of records are migrated
2. Configure service to read from MongoDB (dual-write still active)
3. Monitor performance and error rates for 1 week
4. Rollback to SQL reads if issues detected

**Phase 4: Write Cutover**
1. After successful read cutover and monitoring period
2. Configure service to write only to MongoDB
3. Stop dual-write to SQL Server
4. Monitor for 2 weeks

**Phase 5: Cleanup**
1. Archive SQL Server data for backup
2. Drop SQL Server indexes (retain table for rollback capability)
3. Remove Caffeine cache configuration
4. Update documentation

### 4.2 Migration Execution Details

**Batch Processing:**
- Batch Size: 10,000 records per iteration
- Execution Window: Nighttime only (configurable hours)
- Processing Strategy: Order by ID ascending to ensure consistent resume
- Transaction Management: Commit per batch for resume capability
- Error Handling: Log errors, mark failed records, continue processing

**Resume Capability:**
- Track last successfully migrated ID in migration status table
- On resume, query for records with ID > last_migrated_id
- Support multiple concurrent migrations for different databases
- Store migration state in SQL Server table: `WFMARCHIVE_MIGRATION_STATUS`

**Progress Tracking:**
```sql
CREATE TABLE WFMARCHIVE_MIGRATION_STATUS (
  ID UNIQUEIDENTIFIER PRIMARY KEY,
  DATABASE_NAME VARCHAR(255) NOT NULL,
  ENTITY_NAME VARCHAR(100) NOT NULL,
  TOTAL_RECORDS BIGINT,
  MIGRATED_RECORDS BIGINT,
  FAILED_RECORDS BIGINT,
  LAST_MIGRATED_ID UNIQUEIDENTIFIER,
  START_TIME DATETIME,
  END_TIME DATETIME,
  STATUS VARCHAR(50),  -- RUNNING, PAUSED, COMPLETED, FAILED
  ERROR_MESSAGE TEXT
)
```

**Scheduling:**
- JMX Bean for manual execution
- Scheduled task for automatic nightly execution
- Configuration properties:
  - `wfmarchive.migration.folderkeys.enabled`: Enable/disable migration
  - `wfmarchive.migration.folderkeys.startHour`: Start hour (default: 22)
  - `wfmarchive.migration.folderkeys.endHour`: End hour (default: 6)
  - `wfmarchive.migration.folderkeys.batchSize`: Records per batch (default: 10000)
  - `wfmarchive.migration.folderkeys.readSource`: SQL or MONGODB
  - `wfmarchive.migration.folderkeys.writeMode`: SQL_ONLY, DUAL_WRITE, MONGODB_ONLY

## 5. Technical Implementation Details

### 5.1 Service Implementation Pattern

**FolderKeysServiceBean Modifications:**

```groovy
@Service(FolderKeysService.NAME)
public class FolderKeysServiceBean implements FolderKeysService {

    @Inject
    FolderKeysMigrationConfig migrationConfig

    @Inject
    MongoService mongoService

    @Override
    public List<KeyValueEntity> getFolderKeys(String tenantId, Foldertype foldertype,
                                               int offset, int pageSize,
                                               String keyField, String descField) {

        // Determine read source from configuration
        if (migrationConfig.getReadSource() == ReadSource.MONGODB) {
            return getFolderKeysFromMongo(tenantId, foldertype, offset, pageSize, keyField, descField)
        } else {
            return getFolderKeysFromSQL(tenantId, foldertype, offset, pageSize, keyField, descField)
        }
    }

    // Write operations handle dual-write logic
    def saveFolderKey(FolderKeys folderKey) {
        WriteMode mode = migrationConfig.getWriteMode()

        if (mode == WriteMode.SQL_ONLY || mode == WriteMode.DUAL_WRITE) {
            saveFolderKeyToSQL(folderKey)
        }

        if (mode == WriteMode.DUAL_WRITE || mode == WriteMode.MONGODB_ONLY) {
            saveFolderKeyToMongo(folderKey)
        }
    }
}
```

### 5.2 Migration Service Implementation

**Key Components:**

1. **FolderKeysMigrationService Interface:**
   - Define migration operations
   - Define status checking operations
   - Define verification operations

2. **FolderKeysMigrationServiceBean Implementation:**
   - Leverage existing patterns from `DocumentMigrationServiceBean`
   - Use `MongoService` for MongoDB operations
   - Implement batch processing logic
   - Track migration status
   - Support resume capability

3. **Migration JMX Bean:**
   - Expose migration operations for manual execution
   - Provide status monitoring
   - Enable pause/resume functionality

### 5.3 Data Transformation Logic

**SQL to MongoDB Mapping:**
- Map CUBA UUID to both `_id` (as string) and `cuba_id`
- Denormalize Foldertype.name from relationship
- Denormalize Organization data (name, externalkey) if present
- Convert Date types to ISODate
- Map audit fields directly
- Add migration metadata fields

**Denormalization Strategy:**
- Include foldertype_name to avoid JOIN-equivalent lookups
- Include organization_name and organization_externalkey for display purposes
- Trade storage space for query performance
- Update denormalized data when source entities change (separate service)

### 5.4 MongoDB Connection Management

**Reuse Existing Infrastructure:**
- Use `MongoDBClientBean` for connection pooling
- Use `mongoClientFromReference.get()` for read operations
- Use database-per-archive pattern (no cross-database queries)
- Connection string from existing configuration

**Connection Configuration:**
- Reuse existing MongoDB connection properties
- No additional connection configuration needed
- Connection pooling already handled

### 5.5 Query Translation

**SQL Pattern → MongoDB Equivalent:**

1. **Pagination with OFFSET/FETCH:**
   ```java
   // SQL: OFFSET offset ROWS FETCH NEXT pageSize ROWS ONLY
   // MongoDB: .skip(offset).limit(pageSize)
   mongoCollection.find(filter).skip(offset).limit(pageSize)
   ```

2. **LIKE Pattern Matching:**
   ```java
   // SQL: KEY_ LIKE '%value%'
   // MongoDB: { key: { $regex: /value/i } }
   Pattern regex = Pattern.compile(keyField, Pattern.CASE_INSENSITIVE)
   Document filter = new Document("key", regex)
   ```

3. **Compound Filtering:**
   ```java
   // SQL: WHERE TENANT_ID = ? AND FOLDERTYPE_ID = ?
   // MongoDB: Database separation + field filter
   // Note: No TENANT_ID needed (database = tenant)
   Document filter = new Document("foldertype_id", foldertypeId.toString())
   ```

4. **Sorting:**
   ```java
   // SQL: ORDER BY KEY_
   // MongoDB: .sort(new Document("key", 1))
   mongoCollection.find(filter).sort(new Document("key", 1))
   ```

5. **Count Queries:**
   ```java
   // SQL: SELECT COUNT(*) FROM ...
   // MongoDB: .countDocuments(filter)
   long count = mongoCollection.countDocuments(filter)
   ```

### 5.6 Caching Strategy Changes

**Remove Caffeine Cache:**
- Remove `@Cacheable(value = "getFolderKeys")` annotation
- Remove cache configuration from `ApplicationCacheConfig`
- Remove cache eviction logic for FolderKeys
- Rely on MongoDB's WiredTiger cache and query result cache

**MongoDB Caching:**
- WiredTiger storage engine cache (default behavior)
- Query result cache (automatic)
- Index in memory (hot indexes stay resident)
- No custom cache configuration needed

**Cache Warmup:**
- MongoDB automatically caches frequently accessed data
- Indexes remain in memory for hot queries
- No manual cache warmup required

## 6. Data Model Specifications

### 6.1 Entity Relationship Changes

**Before (SQL Server):**
- FolderKeys → Foldertype (ManyToOne, lazy fetch)
- FolderKeys → Organization (ManyToOne, lazy fetch, optional)
- Foldertype → Database (ManyToOne)

**After (MongoDB):**
- FolderKeys document stores foldertype_id and denormalized foldertype_name
- FolderKeys document stores organization_id and denormalized organization data
- Database separation eliminates need for explicit tenant relationships

**Impact on CUBA Platform:**
- FolderKeys entity remains defined in CUBA
- Entity used for data entry and updates
- MongoDB documents are read-only from CUBA perspective during query operations
- CRUD operations through FolderKeysService maintain entity relationships

### 6.2 Data Consistency Strategy

**During Dual-Write Phase:**
- Write to SQL Server first (source of truth)
- On success, write to MongoDB
- On MongoDB write failure, log error but don't rollback SQL
- Background process reconciles inconsistencies

**After Cutover:**
- MongoDB becomes source of truth
- SQL Server table retained for rollback capability (read-only)
- No automatic synchronization back to SQL

**Consistency Verification:**
- Compare record counts between SQL and MongoDB
- Sample random records and compare field values
- Report discrepancies for manual reconciliation
- Run verification before cutover to MongoDB reads

### 6.3 Handling Updates and Deletes

**During Dual-Write:**
- Updates: Write to both SQL and MongoDB
- Deletes: Delete from both SQL and MongoDB (soft delete pattern)
- Version field maintained in both systems
- Optimistic locking enforced in application layer

**Soft Delete Pattern:**
- Add `deleted` boolean field to MongoDB documents
- Add `deleted_by` and `deleted_date` fields
- Filter out deleted documents in queries (similar to existing pattern in MongoService)
- Retain data for audit purposes

**Conflict Resolution:**
- Use version field for optimistic locking
- Last-write-wins strategy during dual-write
- Log conflicts for manual review

## 7. Performance Considerations

### 7.1 Performance Targets

**Query Performance:**
- Target: 50% improvement in query response times
- Baseline: Measure current average response time for getFolderKeys()
- Success Criteria: New average response time ≤ 50% of baseline
- Measurement: Application-level timing logs and MongoDB profiling

**SQL Server Load:**
- Target: 50% reduction in SQL Server load from FolderKeys queries
- Baseline: Current query count and CPU utilization
- Success Criteria: Query count and CPU reduced by ≥ 50%
- Measurement: SQL Server DMVs and performance counters

**MongoDB Performance:**
- Target: < 100ms average query response for paginated queries
- Target: Index hit ratio > 99%
- Target: No slow queries (> 500ms)
- Measurement: MongoDB profiling and logs

### 7.2 Index Optimization

**Index Size Estimation:**
- 120 million records
- Average document size: ~300 bytes
- Total collection size: ~36 GB
- Index overhead: ~15 GB (estimated)
- Total database footprint: ~51 GB per database

**Index Build Strategy:**
- Build indexes with `background: true` option
- Build during low-traffic periods
- Monitor index build progress with `db.currentOp()`
- Indexes built before data migration starts

**Index Monitoring:**
- Track index usage with `$indexStats`
- Identify and drop unused indexes
- Monitor index size growth
- Rebuild indexes if fragmentation detected

### 7.3 Batch Processing Performance

**Batch Size Tuning:**
- Start with 10,000 records per batch (configurable)
- Monitor batch processing time
- Adjust batch size if processing time > 5 minutes per batch
- Smaller batches for complex denormalization, larger for simple records

**Memory Management:**
- Stream results from SQL Server (cursor-based)
- Process and insert to MongoDB in batches
- Clear processed records from memory
- Monitor JVM heap usage during migration

**Throttling:**
- Introduce configurable delay between batches
- Monitor MongoDB server load
- Reduce batch size or increase delay if load > 80%
- Priority to production queries over migration

### 7.4 Network Considerations

**Data Transfer:**
- Estimate: 120M records × 300 bytes = 36 GB total transfer
- Network bandwidth: Assume 100 Mbps minimum
- Transfer time: ~1 hour for data (excluding processing time)
- Consider network throttling to avoid impacting production

**Connection Pooling:**
- Reuse existing MongoDB connection pool
- No additional connections needed for migration
- Migration uses same connection pool as production queries
- Monitor connection pool metrics

## 8. Testing Strategy

### 8.1 Unit Testing

**Service Layer Tests:**
- Test FolderKeysServiceBean with mocked MongoDB
- Test query translation logic (SQL to MongoDB filters)
- Test dual-write logic (all three modes)
- Test error handling and retry logic
- Test pagination and filtering

**Migration Service Tests:**
- Test batch processing logic
- Test resume capability (interrupted migration)
- Test progress tracking
- Test verification logic
- Test rollback operations

**Test Data:**
- Create small test datasets (1,000 - 10,000 records)
- Include edge cases: null fields, special characters in keys
- Test with multiple foldertypes and organizations
- Test with different filtering combinations

### 8.2 Integration Testing

**End-to-End Migration Test:**
1. Setup: Create test database with 100,000 records
2. Execute: Run migration in test environment
3. Verify: Compare record counts and sample data
4. Cutover: Switch to MongoDB reads
5. Test: Execute all FolderKeysService methods
6. Rollback: Test rollback to SQL reads
7. Cleanup: Verify no data loss

**Dual-Write Testing:**
- Insert records and verify in both SQL and MongoDB
- Update records and verify changes propagate
- Delete records and verify soft delete works
- Test concurrent updates (optimistic locking)

**Performance Testing:**
- Load test with production-like query patterns
- Measure query response times (SQL vs MongoDB)
- Test with concurrent users (simulate production load)
- Identify and address performance bottlenecks

### 8.3 User Acceptance Testing

**UI Testing:**
- Test FolderKeysNoOrgBrowse screen
- Verify pagination works correctly
- Verify filtering by key and description
- Verify sorting functionality
- Test with production users in staging

**Process Testing:**
- Test process instances that use FolderKeys
- Verify archive operations work correctly
- Test database copy operations
- Verify role-based access control

### 8.4 Monitoring and Validation

**Migration Monitoring:**
- Track records processed per hour
- Monitor error rates and failure reasons
- Alert on migration stalls (no progress for 1 hour)
- Dashboard showing migration status for all databases

**Post-Migration Validation:**
- Record count verification: SQL count == MongoDB count
- Sample data comparison: Random 1,000 records match exactly
- Query result comparison: Same queries return same results
- Performance baseline comparison: Response times meet targets

**Production Monitoring:**
- Monitor MongoDB query response times
- Track error rates for FolderKeys operations
- Monitor SQL Server load reduction
- Alert on anomalies (sudden increase in errors or response times)

## 9. Rollback Plan

### 9.1 Rollback Triggers

**Automated Rollback Triggers:**
- Error rate > 5% for FolderKeys operations
- Average query response time > 2x baseline
- MongoDB connection failures > 10 per hour
- Data consistency verification fails

**Manual Rollback Decision Factors:**
- Critical bugs discovered in production
- Unacceptable performance degradation
- Data integrity concerns
- Stakeholder decision

### 9.2 Rollback Procedures

**Phase 3 Rollback (Reading from MongoDB):**
1. Update configuration: Set `readSource` to `SQL`
2. Restart application servers (or use JMX for dynamic config)
3. Verify queries return expected results
4. Monitor for 24 hours
5. Continue dual-write (no data loss)

**Phase 4 Rollback (Writing to MongoDB Only):**
1. Update configuration: Set `writeMode` to `DUAL_WRITE`
2. Synchronize data: Copy MongoDB updates back to SQL
3. Verify data consistency
4. Update configuration: Set `readSource` to `SQL`
5. Update configuration: Set `writeMode` to `SQL_ONLY`
6. Monitor for 24 hours

**Data Synchronization for Rollback:**
- Identify records modified in MongoDB after SQL write cutoff
- Use migration_date field to find records modified only in MongoDB
- Copy these records back to SQL Server
- Verify no data loss
- Run consistency checks

### 9.3 Rollback Testing

**Rollback Scenarios:**
1. Rollback immediately after cutover (Phase 3)
2. Rollback after 1 week of MongoDB reads (Phase 3)
3. Rollback after write cutover (Phase 4)
4. Rollback with active users and ongoing updates

**Rollback Validation:**
- Verify all operations work correctly after rollback
- Verify no data loss occurred
- Verify performance returns to baseline
- Test dual-write resumes correctly

### 9.4 Data Retention

**SQL Server Data:**
- Retain SQL Server table for 6 months after successful cutover
- Archive to backup storage after 6 months
- Keep indexes disabled to save space
- Document restoration procedure

**MongoDB Data:**
- If rollback occurs, optionally clear MongoDB data
- If rollback is permanent, drop MongoDB collections
- If temporary rollback, retain MongoDB data for re-cutover
- Document cleanup procedures

## 10. Success Criteria

### 10.1 Migration Success Metrics

**Data Migration:**
- ✓ 100% of 120 million records successfully migrated
- ✓ Record count in MongoDB matches SQL Server
- ✓ Sample verification: 10,000 random records match exactly
- ✓ Zero data loss (all fields preserved)
- ✓ All indexes created successfully

**Migration Process:**
- ✓ Migration completed within planned timeframe
- ✓ Resume capability tested and working
- ✓ Migration status tracking accurate
- ✓ Error rate < 0.1% (errors logged and addressed)

### 10.2 Performance Success Metrics

**Query Performance:**
- ✓ Average query response time improved by ≥ 50%
- ✓ 99th percentile response time < 500ms
- ✓ No queries slower than 1 second
- ✓ Page load times for FolderKeys screens improved

**SQL Server Load:**
- ✓ FolderKeys query count on SQL Server reduced by ≥ 50%
- ✓ SQL Server CPU utilization for FolderKeys reduced by ≥ 50%
- ✓ SQL Server connection pool freed for other operations

**MongoDB Performance:**
- ✓ Average query response time < 100ms
- ✓ Index hit ratio > 99%
- ✓ No slow query log entries for FolderKeys
- ✓ MongoDB server load within acceptable limits (< 70% CPU)

### 10.3 Operational Success Metrics

**Reliability:**
- ✓ Zero downtime during migration
- ✓ Zero production incidents related to migration
- ✓ Error rate < 0.01% after cutover
- ✓ No data consistency issues reported

**User Experience:**
- ✓ No user-reported issues with FolderKeys functionality
- ✓ UI screens load faster (user perception)
- ✓ No changes to user workflows
- ✓ User acceptance testing passed

**System Health:**
- ✓ Application stability maintained
- ✓ No memory leaks or resource exhaustion
- ✓ Monitoring and alerting in place
- ✓ Documentation updated

### 10.4 Business Success Metrics

**Cost Efficiency:**
- Reduced SQL Server licensing costs (future potential)
- Reduced SQL Server hardware requirements
- Improved scalability for future growth

**Technical Debt:**
- Reduced complexity of SQL Server schema
- Improved alignment with microservices architecture
- Better positioned for future MongoDB-based features

## 11. Dependencies and Constraints

### 11.1 Technical Dependencies

**Existing Infrastructure:**
- MongoDB cluster operational and accessible
- MongoDB Java Driver 4.3.4 (already integrated)
- MongoService and MongoServiceBean (already implemented)
- MongoDBClientBean connection management (already implemented)
- CUBA Platform 7.2.19 (current version)

**Service Dependencies:**
- FolderKeysService interface (must remain unchanged)
- All consumers of FolderKeysService (no changes required)
- Foldertype entity and service (for denormalization)
- Organization entity and service (for denormalization)
- DataManager (for CUBA entity operations)

**Database Dependencies:**
- SQL Server operational during migration
- MongoDB databases created for all archives
- Network connectivity between application and MongoDB
- Sufficient storage space on MongoDB servers

### 11.2 Configuration Requirements

**Application Properties:**
```properties
# Migration control
wfmarchive.migration.folderkeys.enabled = true
wfmarchive.migration.folderkeys.readSource = SQL | MONGODB
wfmarchive.migration.folderkeys.writeMode = SQL_ONLY | DUAL_WRITE | MONGODB_ONLY
wfmarchive.migration.folderkeys.batchSize = 10000
wfmarchive.migration.folderkeys.startHour = 22
wfmarchive.migration.folderkeys.endHour = 6
wfmarchive.migration.folderkeys.pauseOnError = true
wfmarchive.migration.folderkeys.verifyAfterBatch = true
```

**MongoDB Configuration:**
- Reuse existing MongoDB connection string
- No additional configuration needed
- Database-per-archive pattern (already established)

### 11.3 Operational Constraints

**Execution Windows:**
- Migration runs only during nighttime (22:00 - 06:00 configurable)
- Batch processing pauses during business hours
- Resume automatically next night
- Manual execution available via JMX

**Resource Constraints:**
- Migration uses existing MongoDB connection pool (no additional connections)
- Batch processing throttled to avoid impacting production
- Monitor and adjust batch size based on performance
- Priority to production queries over migration queries

**Time Constraints:**
- Total migration estimated: 4-6 weeks (120M records at 10K per batch)
- Phase 1 (Preparation): 1 week
- Phase 2 (Data Migration): 4-6 weeks
- Phase 3 (Read Cutover): 1 week monitoring
- Phase 4 (Write Cutover): 2 weeks monitoring
- Phase 5 (Cleanup): 1 week

### 11.4 Business Constraints

**Zero Downtime Requirement:**
- No planned downtime for migration
- Dual-write ensures no data loss
- Rollback capability for issues
- Transparent to end users

**Data Integrity Requirement:**
- 100% data accuracy required
- Verification before cutover mandatory
- Audit trail for all migrations
- Backup and restore capability

**Compatibility Requirement:**
- No changes to service interfaces
- No changes to UI screens
- No changes to user workflows
- Existing integrations continue working

### 11.5 External Dependencies

**None:**
- Migration is self-contained within WFM Archive application
- No external systems impacted
- No third-party integrations affected
- No external data sources involved

## 12. Timeline and Phases

### 12.1 Detailed Implementation Timeline

**Week 1-2: Phase 1 - Preparation**
- Day 1-2: Create FolderKeysMigrationService interface and bean skeleton
- Day 3-4: Implement MongoDB document schema and collection creation
- Day 5-6: Implement index creation logic (reuse MongoService patterns)
- Day 7-8: Modify FolderKeysServiceBean for dual-write support
- Day 9-10: Add configuration properties and JMX beans
- Day 11-12: Unit testing of all new components
- Day 13-14: Code review, staging deployment, integration testing

**Week 3-8: Phase 2 - Data Migration**
- Week 3: Deploy hybrid service to production (SQL reads, dual writes)
- Week 3: Create migration status table and initialize status records
- Week 3: Verify dual-write working correctly
- Week 4-8: Execute nightly batch migrations (10,000 records per batch)
  - ~2.4M records per night (240 batches × 10K records)
  - 50 nights to complete 120M records
  - Monitor progress daily
  - Address errors and failed batches
  - Adjust batch size if needed
- Week 8: Complete data migration, verify 100% migrated

**Week 9: Phase 3 - Read Cutover**
- Day 1: Run final verification (count check, sample comparison)
- Day 2: Update configuration to read from MongoDB (dual-write continues)
- Day 2: Deploy configuration change during maintenance window
- Day 3-7: Monitor performance, error rates, and user feedback
- Day 7: Decision point: Continue or rollback

**Week 10-11: Phase 4 - Write Cutover**
- Week 10 Day 1: Update configuration to MongoDB-only writes
- Week 10 Day 1: Deploy configuration change
- Week 10-11: Intensive monitoring (2 weeks)
- Week 11: Decision point: Continue or rollback

**Week 12: Phase 5 - Cleanup**
- Day 1-2: Archive SQL Server data
- Day 3: Drop SQL Server indexes (retain table)
- Day 4: Remove Caffeine cache configuration
- Day 5: Update documentation
- Day 6-7: Final performance validation and reporting

**Total Duration:** 12 weeks (3 months)

### 12.2 Critical Milestones

| Milestone | Target Date | Success Criteria |
|-----------|-------------|------------------|
| Preparation Complete | End of Week 2 | Staging environment tested, all components ready |
| Dual-Write Active | Week 3 | Writes confirmed in both SQL and MongoDB |
| 25% Migration Complete | Week 5 | 30M records migrated, no major issues |
| 50% Migration Complete | Week 6 | 60M records migrated, performance validated |
| 75% Migration Complete | Week 7 | 90M records migrated, on schedule |
| 100% Migration Complete | Week 8 | All 120M records migrated, verified |
| Read Cutover Complete | Week 9 | MongoDB reads successful, performance targets met |
| Write Cutover Complete | Week 10 | MongoDB-only writes, SQL Server load reduced |
| Project Complete | Week 12 | All cleanup done, documentation updated |

### 12.3 Risk Mitigation Schedule

**High-Risk Periods:**
1. Week 3: Dual-write activation (risk: dual-write failures)
   - Mitigation: Intensive monitoring, rollback plan ready
   - Rollback: Disable dual-write, return to SQL-only

2. Week 9: Read cutover (risk: query performance issues)
   - Mitigation: Staged rollout, canary testing
   - Rollback: Switch back to SQL reads (30 minutes)

3. Week 10: Write cutover (risk: data loss or corruption)
   - Mitigation: Verify migration complete, test in staging
   - Rollback: Re-enable dual-write, sync data (2 hours)

**Contingency Time:**
- Built-in buffer: 2 weeks after Week 12
- Available for addressing unexpected issues
- Can extend migration phase if needed
- Can extend monitoring phases if issues detected

### 12.4 Communication Plan

**Weekly Status Updates:**
- Migration progress (% complete)
- Performance metrics vs targets
- Issues encountered and resolutions
- Upcoming milestones

**Stakeholder Notifications:**
- Before each cutover (Phase 3, Phase 4)
- Immediate notification of any rollback
- Completion notification with final metrics

**Documentation Updates:**
- Update as each phase completes
- Document any deviations from plan
- Capture lessons learned
- Update operational procedures

---

## Appendix: Reference to Existing Patterns

### A. DocumentMigrationServiceBean Patterns to Reuse

Located at: `/Users/torbenmerrald/IdeaProjects/wfmarchive/modules/core/src/dk/bpas/wfmarchive/service/DocumentMigrationServiceBean.groovy`

**Patterns to Follow:**
- Batch processing with configurable batch size
- SQL connection management and error handling
- Progress tracking with counters
- Tenant and database iteration pattern
- Transaction management per batch
- Logging and error handling
- Integration with MongoService

**Code Patterns:**
```groovy
// Batch query pattern
"SELECT ... FETCH FIRST ${nRows} ROWS ONLY"

// Progress counter
def counter = 0
sql.eachRow(selectDocuments) { row ->
    // Process each row
    counter = counter + 1
}

// Error handling with try-catch-finally
try {
    conn = sqlDataService.getConnection()
    // Migration logic
} catch (RuntimeException ex) {
    log.error(ex.message)
    throw ex
} finally {
    conn?.close()
}
```

### B. MongoService Patterns to Reuse

Located at: `/Users/torbenmerrald/IdeaProjects/wfmarchive/modules/core/src/dk/bpas/wfmarchive/service/MongoServiceBean.groovy`

**Patterns to Follow:**
- MongoDB connection management via MongoDBClientBean
- Database-per-archive pattern
- Index creation with background builds
- Query patterns with filters and pagination
- Document structure patterns
- Error handling for MongoDB operations

**Code Patterns:**
```groovy
// Get MongoDB database
MongoDatabase mongoDatabase = getMongoClient().getDatabase(databaseName)
MongoCollection mongoCollection = mongoDatabase.getCollection(collectionName)

// Create indexes
mongoCollection.createIndex(
    Indexes.compoundIndex(
        Indexes.ascending("field1"),
        Indexes.ascending("field2")
    ),
    new IndexOptions().name("indexName").background(true)
)

// Query with filter and pagination
Document filter = new Document("field", value)
MongoCursor<Document> iterator = mongoCollection
    .find(filter)
    .skip(offset)
    .limit(pageSize)
    .iterator()
```

### C. FolderKeysService Current Implementation

Located at: `/Users/torbenmerrald/IdeaProjects/wfmarchive/modules/core/src/dk/bpas/wfmarchive/service/FolderKeysServiceBean.groovy`

**Current Query Patterns:**
```groovy
// Paginated query with filtering
String selectSql = "SELECT ... FROM WFMARCHIVE_FOLDER_KEYS K
                    WHERE K.TENANT_ID = '${tenantId}'
                    AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}'
                    AND K.KEY_ LIKE '%${keyField}%'
                    ORDER BY K.TENANT_ID, K.FOLDERTYPE_ID, K.KEY_
                    OFFSET ${offset} ROWS FETCH NEXT ${pageSize} ROWS ONLY"

// Count query
String selectSql = "SELECT COUNT(*) as NUMBEROFROWS
                    FROM WFMARCHIVE_FOLDER_KEYS K
                    WHERE K.TENANT_ID = '${tenantId}'
                    AND K.FOLDERTYPE_ID = '${foldertype.getId().toString()}'"
```

**These patterns must be translated to MongoDB equivalents while maintaining the same result format.**
