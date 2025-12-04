# Tasks: Optimize FolderKeys Indexing

## 1. Database Migration
- [x] 1.1 Create SQL migration script for new covering index on WFMARCHIVE_FOLDER_KEYS
  - MSSQL: `modules/core/db/update/mssql/25/251202-1-updateFolderKeysIndex.sql`
  - PostgreSQL: `modules/core/db/update/postgres/25/10/251202-1-updateFolderKeysIndex.sql`
- [x] 1.2 Update FolderKeys.java entity with @Index annotation
  - Entity: `modules/global/src/dk/bpas/wfmarchive/entity/FolderKeys.java`
  - Note: JPA @Index doesn't support INCLUDE columns; full index defined in migration script
- [ ] 1.3 Test migration script on development database
- [ ] 1.4 Verify index creation with `sys.indexes` query

### Idempotent Script (Safe for Manual Pre-Deployment)

Use this script if you want to manually add the index before the application upgrade:

```sql
-- Safe to run multiple times - checks if index exists first
-- WARNING: Takes 15-45 min on 150M rows, table LOCKED during build (Standard Edition)
-- Monitor progress: SELECT * FROM sys.dm_exec_requests WHERE command LIKE '%INDEX%'
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE'
    AND object_id = OBJECT_ID('WFMARCHIVE_FOLDER_KEYS')
)
BEGIN
    CREATE NONCLUSTERED INDEX IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE
    ON WFMARCHIVE_FOLDER_KEYS (ID)
    INCLUDE (DESCRIPTION, VERSION, UPDATE_TS, UPDATED_BY)
    WITH (SORT_IN_TEMPDB = ON, MAXDOP = 4);
    -- SORT_IN_TEMPDB: Reduces load on main database during build
    -- MAXDOP = 4: Uses 4 parallel threads (adjust based on server CPU)

    PRINT 'Index IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE created successfully';
END
ELSE
BEGIN
    PRINT 'Index IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE already exists - skipping';
END
```

### CUBA Migration Script

The migration script in `modules/core/db/update/mssql/25/` should also use the idempotent pattern:

```sql
-- File: 251202-1-updateFolderKeysIndex.sql
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE'
    AND object_id = OBJECT_ID('WFMARCHIVE_FOLDER_KEYS')
)
CREATE NONCLUSTERED INDEX IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE
ON WFMARCHIVE_FOLDER_KEYS (ID)
INCLUDE (DESCRIPTION, VERSION, UPDATE_TS, UPDATED_BY);
```

**Note:** CUBA tracks executed scripts in `SYS_DB_CHANGELOG`, so each migration script only runs once per database. However, using the `IF NOT EXISTS` pattern provides extra safety if:
- You manually apply the index before upgrade
- The migration is accidentally run twice
- You restore a database backup and re-run migrations

## 2. Testing
- [ ] 2.1 Simulate concurrent archiving load (20+ threads) on test environment
- [ ] 2.2 Monitor SQL Server for deadlocks using Extended Events or DMV queries
- [ ] 2.3 Compare deadlock frequency before and after index change

## 3. Deployment

### Production Considerations (150M+ rows, Standard Edition)

**Index creation will take 15-45 minutes and LOCK the table during build.**

Recommended approach:
1. Schedule a maintenance window (off-peak hours)
2. Stop the application or put it in maintenance mode
3. Run the index creation script manually
4. Monitor progress with: `SELECT * FROM sys.dm_exec_requests WHERE command LIKE '%INDEX%'`
5. Restart the application after completion

### Deployment Checklist
- [ ] 3.1 Schedule maintenance window for production
- [ ] 3.2 Apply migration to staging environment (test timing)
- [ ] 3.3 Run load test on staging to verify deadlock fix
- [ ] 3.4 Stop application/enable maintenance mode
- [ ] 3.5 Run index creation script manually on production
- [ ] 3.6 Verify index exists: `SELECT * FROM sys.indexes WHERE name = 'IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE'`
- [ ] 3.7 Restart application
- [ ] 3.8 Monitor production for deadlock events post-deployment
