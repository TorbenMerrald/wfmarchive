-- Covering index to prevent deadlocks during concurrent DESCRIPTION updates
-- Safe to run multiple times (idempotent)
--
-- WARNING: For large tables (150M+ rows), this may take 15-45 minutes.
-- The table will be LOCKED during index creation (Standard Edition).
-- Consider running manually during a maintenance window.
--
-- To monitor progress, run in another session:
--   SELECT * FROM sys.dm_exec_requests WHERE command LIKE '%INDEX%'
--
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE'
    AND object_id = OBJECT_ID('WFMARCHIVE_FOLDER_KEYS')
)
CREATE NONCLUSTERED INDEX IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE
ON WFMARCHIVE_FOLDER_KEYS (ID)
INCLUDE (DESCRIPTION, VERSION, UPDATE_TS, UPDATED_BY)
WITH (SORT_IN_TEMPDB = ON, MAXDOP = 4);