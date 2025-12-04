# Change: Optimize FolderKeys Indexing to Eliminate Deadlocks

## Why

During high-volume archiving operations (20+ concurrent threads), the application experiences SQL Server deadlocks when updating the `DESCRIPTION` column on `WFMARCHIVE_FOLDER_KEYS`. The current unique index `IDX_WFMARCHIVE_FOLDER_KEYS_UNQ` on `(TENANT_ID, FOLDERTYPE_ID, ORGANIZATION_ID, KEY_)` causes lock escalation issues because:

1. The index includes columns used for row identification but the `DESCRIPTION` column is not indexed
2. SQL Server must acquire additional locks when updating non-indexed columns in tables with unique constraints
3. Concurrent UPDATE statements on the same range of rows cause lock ordering conflicts

## What Changes

- Add a covering index that includes `DESCRIPTION` column to reduce lock contention
- Add index on `ID` column to optimize single-row lookups during UPDATE operations
- Optionally drop the migration-specific index `IDX_WFMARCHIVE_FOLDER_KEYS_MIGRATE` after MongoDB migration is complete (if applicable)

### Index Strategy

**New index to add:**
```sql
CREATE NONCLUSTERED INDEX IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE
ON WFMARCHIVE_FOLDER_KEYS (ID)
INCLUDE (DESCRIPTION, VERSION, UPDATE_TS, UPDATED_BY);
```

This index:
- Uses `ID` as the key for direct row lookups (most UPDATE operations use primary key)
- Includes `DESCRIPTION` and audit columns as covered columns to avoid key lookups
- Reduces lock duration by enabling index-only updates

**Rationale:**
- SQL Server acquires fewer locks when all columns being updated are covered by an index
- Single-column key (`ID`) provides consistent lock ordering across concurrent transactions
- Reduces deadlock probability by minimizing time locks are held

## Impact

- Affected specs: None (new capability)
- Affected code: Database migration scripts only
- Affected tables: `WFMARCHIVE_FOLDER_KEYS`
- **No application code changes required**
- Migration is additive (new index) and can be applied without downtime