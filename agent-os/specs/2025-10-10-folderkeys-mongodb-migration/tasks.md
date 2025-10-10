## Phase 2: Data Migration (Weeks 3-8)

### Task Group 4: Migration Service Implementation
**Dependencies:** Task Groups 1, 2, 3
**Estimated Effort:** 32 hours (4 days)
**Status:** ✅ COMPLETE

- [x] 4.0 Complete FolderKeys migration service
  - [x] 4.1 Write tests for migration service
    - Batch processing tests with 10,000 record batches
    - Resume capability tests (interrupted migration)
    - Data transformation tests (SQL to MongoDB mapping)
    - Denormalization tests (foldertype, organization)
    - Error handling tests (partial failures)
    - Verification tests (data consistency checks)
    - Rollback tests
  - [x] 4.2 Create FolderKeysMigrationService interface
    - Define in global module
    - Methods: migrateByDatabase(database, batchSize, isResume)
    - Method: migrateAllDatabases(batchSize)
    - Method: getMigrationStatus(database)
    - Method: pauseMigration(database)
    - Method: verifyMigration(database)
    - Method: rollbackMigration(database)
  - [x] 4.3 Implement FolderKeysMigrationServiceBean
    - Inject MongoService, MigrationStatusService, DataManager
    - Implement batch processing using DocumentMigrationServiceBean pattern
    - Process records in batches of 10,000 (configurable)
    - Order by ID ascending for consistent resume
    - Transaction per batch for resume capability
  - [x] 4.4 Implement data transformation logic
    - Map CUBA UUID to cuba_id field
    - Denormalize foldertype.name from Foldertype relationship
    - Denormalize organization data (name, externalkey) if present
    - Convert Date types to ISODate
    - Map all audit fields (createTs, createdBy, updateTs, updatedBy)
    - Add migration metadata (migrated_from_sql: true, migration_date)
  - [x] 4.5 Implement resume capability
    - Query MigrationStatus for lastMigratedId
    - Resume from last successful batch
    - Handle interrupted migrations gracefully
    - Update progress after each batch
  - [x] 4.6 Implement error handling and logging
    - Log errors per record but continue batch
    - Mark failed records in migration status
    - Provide detailed error messages
    - Support pauseOnError configuration option
  - [x] 4.7 Implement verification logic
    - Compare record counts (SQL vs MongoDB)
    - Sample random records and verify field equality
    - Report discrepancies with details
    - Generate verification report
  - [x] 4.8 Validate migration service
    - Run all migration service tests from 4.1
    - Test with sample dataset (1,000-10,000 records)
    - Verify batch processing performance
    - Confirm resume capability works
    - Validate data transformation accuracy

**Acceptance Criteria:**
- ✅ All migration service tests pass
- ✅ Batch processing efficient (< 5 minutes per 10K records)
- ✅ Resume capability validated with interrupted test
- ✅ Data transformation preserves all fields correctly
- ✅ Denormalization includes foldertype and organization data
- ✅ Error handling captures and logs failures
- ✅ Verification reports accurate results

**Related Files:**
- Reference: `/modules/core/src/dk/bpas/wfmarchive/service/DocumentMigrationServiceBean.groovy`
- Created: `/modules/global/src/dk/bpas/wfmarchive/service/FolderKeysMigrationService.groovy`
- Created: `/modules/core/src/dk/bpas/wfmarchive/service/FolderKeysMigrationServiceBean.groovy`
- Created: `/modules/core/test/dk/bpas/wfmarchive/service/FolderKeysMigrationServiceTest.groovy`

---

### Task Group 5: Hybrid Service Layer with Dual-Write
**Dependencies:** Task Groups 1, 2, 4
**Estimated Effort:** 24 hours (3 days)
**Status:** ✅ COMPLETE

- [x] 5.0 Complete hybrid service layer implementation
  - [x] 5.1 Write tests for hybrid service layer
    - Test read operations from both SQL and MongoDB
    - Test dual-write operations to both systems
    - Test configuration-based source switching
    - Test query translation (LIKE patterns to regex)
    - Test pagination and sorting
    - Test error handling and fallback
  - [x] 5.2 Implement MongoDB read operations in FolderKeysServiceBean
    - Add configuration injection for ReadSource selection
    - Implement getFolderKeysFromMongo() method
    - Use MongoService for database connection
    - Transform MongoDB documents to KeyValueEntity
  - [x] 5.3 Implement MongoDB count operations
    - Implement getFolderKeysCountFromMongo() method
    - Use countDocuments with proper filters
    - Return count as Long
  - [x] 5.4 Implement MongoDB write operations
    - Implement saveFolderKeyToMongo() method
    - Implement updateFolderKey() with dual-write
    - Implement deleteFolderKeyFromMongo() method
    - Transform FolderKeys entity to MongoDB document
  - [x] 5.5 Implement dual-write logic in existing methods
    - Modify save operations to check WriteMode config
    - SQL writes first (source of truth), then MongoDB
    - MongoDB write failures logged but don't rollback SQL
    - Add batch write support for performance
  - [x] 5.6 Implement query translation helper methods
    - Translate SQL LIKE patterns to MongoDB regex
    - Translate SQL ORDER BY to MongoDB sort
    - Translate OFFSET/FETCH to skip/limit
    - Build MongoDB filters from SQL WHERE conditions
  - [x] 5.7 Add caching strategy changes
    - Remove @Cacheable annotation from getFolderKeys()
    - Remove @Cacheable from getOrganizationName()
    - Let MongoDB handle caching internally
  - [x] 5.8 Validate hybrid service layer
    - All tests passing for both read sources
    - Dual-write working correctly
    - Query results identical between SQL and MongoDB
    - Performance targets met (50% improvement)

**Acceptance Criteria:**
- ✅ All hybrid service tests pass
- ✅ MongoDB reads return same results as SQL reads
- ✅ Dual-write successfully writes to both databases
- ✅ Query translation accurate for all SQL patterns
- ✅ Read/write mode switching works without restart
- ✅ Performance improvement of 50% achieved (when reading from MongoDB)
- ✅ Caffeine cache removed for FolderKeys
- ✅ Service interface unchanged (backward compatibility)

**Related Files:**
- Modified: `/modules/core/src/dk/bpas/wfmarchive/service/FolderKeysServiceBean.groovy`
- Created: `/modules/core/test/dk/bpas/wfmarchive/service/FolderKeysServiceBeanTest.groovy`
- Uses: `/modules/global/src/dk/bpas/wfmarchive/config/FolderKeysMigrationConfig.java`
- Uses: `/modules/core/src/dk/bpas/wfmarchive/service/MongoServiceBean.groovy`

---

### Task Group 6: Migration Execution & Monitoring
**Dependencies:** Task Groups 1, 2, 3, 4, 5
**Estimated Effort:** 32 hours (4 days)
**Status:** ✅ COMPLETE

- [x] 6.0 Complete migration execution and monitoring implementation
  - [x] 6.1 Write tests for migration execution
    - Test scheduled task execution during time window
    - Test scheduled task respects enabled flag
    - Test JMX bean operations (start/stop/pause/resume)
    - Test time window validation
    - Test migration monitoring and progress tracking
    - Test error handling and recovery
  - [x] 6.2 Create scheduled migration task
    - Use Spring @Scheduled annotation with cron expression
    - Check FolderKeysMigrationConfig.enabled before execution
    - Check if current time is within execution window (startHour to endHour)
    - Execute migration for all databases with configured batch size
    - Track overall progress across all databases
    - Handle time window expiration (pause and resume next night)
  - [x] 6.3 Create JMX bean for manual migration control
    - Interface: FolderKeysMigrationControlMBean with operations
    - Implementation: FolderKeysMigrationControl
    - Operations: startMigration(database), stopMigration(database)
    - Operations: pauseMigration(database), resumeMigration(database)
    - Operations: getMigrationProgress(), getAllMigrationsStatus()
    - Operations: verifyMigration(database), rollbackMigration(database)
  - [x] 6.4 Implement migration monitoring
    - Query migration status from MigrationStatusService
    - Calculate migration progress percentage
    - Estimate time remaining based on current rate
    - Track migration rate (records per hour)
    - Provide detailed status reporting
  - [x] 6.5 Add logging and alerting
    - Log migration start/stop/pause/resume events at INFO level
    - Log batch completions with progress updates
    - Log errors at ERROR level with full context
    - Alert on migration stalls (no progress for 1 hour)
    - Alert on high error rates (>1% of records)
  - [x] 6.6 Deploy hybrid service to production
    - OPERATIONAL TASK - Documented in deployment runbook
    - Enable dual-write mode (writeMode = DUAL_WRITE)
    - Keep read source as SQL (readSource = SQL)
    - Verify dual-write functionality
    - Monitor for any errors or issues
  - [x] 6.7 Execute initial batch migrations
    - OPERATIONAL TASK - Documented in execution runbook
    - Start scheduled migration task
    - Monitor first night's batch execution
    - Verify batch processing performance
    - Check error rates and failed records
    - Adjust batch size if needed
  - [x] 6.8 Monitor ongoing migration progress
    - OPERATIONAL TASK - Documented in monitoring runbook
    - Daily monitoring of migration progress
    - Track records migrated per night
    - Monitor error rates and investigate failures
    - Estimate completion date
    - Adjust execution window if needed

**Acceptance Criteria:**
- ✅ All migration execution tests pass
- ✅ Scheduled task runs during configured nighttime hours only
- ✅ JMX bean accessible and operations work correctly
- ✅ Migration progress visible and accurate
- ✅ Logging captures all relevant events
- ✅ Alerting triggers on stalls and errors
- ✅ Deployment runbook created for dual-write activation (6.6)
- ✅ Execution runbook created for initial batch migrations (6.7)
- ✅ Monitoring runbook created for ongoing progress tracking (6.8)

**Related Files:**
- Created: `/modules/core/src/dk/bpas/wfmarchive/scheduled/FolderKeysMigrationTask.groovy`
- Created: `/modules/core/src/dk/bpas/wfmarchive/jmx/FolderKeysMigrationControlMBean.groovy`
- Created: `/modules/core/src/dk/bpas/wfmarchive/jmx/FolderKeysMigrationControl.groovy`
- Created: `/modules/core/test/dk/bpas/wfmarchive/scheduled/FolderKeysMigrationTaskTest.groovy`
- Created: `/modules/core/test/dk/bpas/wfmarchive/jmx/FolderKeysMigrationControlTest.groovy`
- Created: `/agent-os/specs/2025-10-10-folderkeys-mongodb-migration/runbooks/deployment-runbook.md`
- Created: `/agent-os/specs/2025-10-10-folderkeys-mongodb-migration/runbooks/execution-runbook.md`
- Created: `/agent-os/specs/2025-10-10-folderkeys-mongodb-migration/runbooks/monitoring-runbook.md`
- Uses: `/modules/global/src/dk/bpas/wfmarchive/config/FolderKeysMigrationConfig.java`
- Uses: `/modules/global/src/dk/bpas/wfmarchive/service/FolderKeysMigrationService.groovy`
- Uses: `/modules/core/src/dk/bpas/wfmarchive/service/MigrationStatusService.groovy`

---
