# FolderKeys Storage Spec Delta

## ADDED Requirements

### Requirement: Deadlock-Resistant Index for Description Updates

The WFMARCHIVE_FOLDER_KEYS table SHALL have a nonclustered covering index optimized for UPDATE operations on the DESCRIPTION column to prevent deadlocks during high-concurrency archiving.

The index SHALL:
- Use ID as the key column for consistent lock ordering
- Include DESCRIPTION, VERSION, UPDATE_TS, and UPDATED_BY as covered columns
- Be named `IDX_WFMARCHIVE_FOLDER_KEYS_UPDATE`

#### Scenario: Concurrent description updates without deadlock
- **GIVEN** 20+ concurrent archiving threads updating FolderKeys descriptions
- **WHEN** multiple threads attempt to update different FolderKeys rows simultaneously
- **THEN** no deadlock errors SHALL occur
- **AND** all updates SHALL complete successfully

#### Scenario: Single-row update performance
- **GIVEN** a FolderKeys entity with a known ID
- **WHEN** the description is updated via the covering index
- **THEN** the update SHALL not require a key lookup to the clustered index
- **AND** lock duration SHALL be minimized