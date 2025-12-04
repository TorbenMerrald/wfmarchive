-- Covering index to prevent deadlocks during concurrent DESCRIPTION updates
-- PostgreSQL version (INCLUDE syntax supported since PostgreSQL 11)
CREATE INDEX IF NOT EXISTS IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE
ON WFMARCHIVE_FOLDER_KEYS (ID)
INCLUDE (DESCRIPTION, VERSION, UPDATE_TS, UPDATED_BY);