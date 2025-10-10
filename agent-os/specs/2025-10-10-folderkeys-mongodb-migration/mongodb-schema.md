# FolderKeys MongoDB Document Schema

## Overview

This document defines the MongoDB document schema for the FolderKeys collection. The schema follows the database-per-archive pattern where each archive/tenant has its own MongoDB database, eliminating the need for TENANT_ID in documents.

## Collection Name

- **Collection**: `folderkeys`
- **Database Pattern**: One database per archive/tenant (e.g., `archive1`, `archive2`)

## Document Structure

```javascript
{
  // Primary Identifiers
  _id: ObjectId("..."),                    // MongoDB generated ID
  cuba_id: "uuid-string",                  // Original CUBA UUID for backwards compatibility

  // Foldertype Reference (Denormalized)
  foldertype_id: "uuid-string",            // Reference to Foldertype entity
  foldertype_name: "string",               // Denormalized for query efficiency

  // Organization Reference (Optional, Denormalized)
  organization_id: "uuid-string",          // Optional, reference to Organization
  organization_name: "string",             // Denormalized, optional
  organization_externalkey: "string",      // Denormalized, optional

  // Core Data
  key: "string",                           // The folder key value (required)
  description: "string",                   // Optional description

  // Version Control
  version: 1,                              // Optimistic locking version

  // Audit Fields
  create_ts: ISODate("2025-10-10T10:00:00Z"),  // Creation timestamp
  created_by: "string",                         // Creator username
  update_ts: ISODate("2025-10-10T11:00:00Z"),  // Update timestamp
  updated_by: "string",                         // Updater username

  // Migration Tracking
  migrated_from_sql: true,                      // Migration tracking flag
  migration_date: ISODate("2025-10-10T12:00:00Z")  // When record was migrated
}
```

## Field Definitions

### Primary Identifiers

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `_id` | ObjectId | Yes | MongoDB-generated unique identifier |
| `cuba_id` | String | Yes | Original CUBA Platform UUID for entity lookup and compatibility |

### Foldertype Reference

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `foldertype_id` | String | Yes | UUID reference to Foldertype entity in SQL Server |
| `foldertype_name` | String | Yes | Denormalized foldertype name for query efficiency |

### Organization Reference

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `organization_id` | String | No | UUID reference to Organization entity in SQL Server |
| `organization_name` | String | No | Denormalized organization name for display |
| `organization_externalkey` | String | No | Denormalized organization external key |

### Core Data

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `key` | String | Yes | The folder key value (business identifier) |
| `description` | String | No | Optional description of the folder key |

### Version Control

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `version` | Integer | Yes | Optimistic locking version number, increments on update |

### Audit Fields

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `create_ts` | ISODate | Yes | Timestamp when document was created |
| `created_by` | String | Yes | Username of creator |
| `update_ts` | ISODate | Yes | Timestamp of last update |
| `updated_by` | String | Yes | Username of last updater |

### Migration Tracking

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `migrated_from_sql` | Boolean | Yes | Flag indicating record was migrated from SQL Server |
| `migration_date` | ISODate | Yes | Timestamp when record was migrated to MongoDB |

## Indexes

### 1. Primary Lookup Index

**Name**: `primaryLookup`
**Fields**: `(foldertype_id, key)`
**Type**: Compound ascending
**Options**: `{ background: true }`
**Purpose**: Fast lookup by foldertype and key (most common query pattern)

```javascript
db.folderkeys.createIndex(
  { foldertype_id: 1, key: 1 },
  { name: "primaryLookup", background: true }
)
```

### 2. Search Index

**Name**: `search`
**Fields**: `(foldertype_id, key, description)`
**Type**: Compound ascending
**Options**: `{ background: true }`
**Purpose**: Support LIKE pattern matching on key and description fields

```javascript
db.folderkeys.createIndex(
  { foldertype_id: 1, key: 1, description: 1 },
  { name: "search", background: true }
)
```

### 3. Organization Index

**Name**: `organization`
**Fields**: `(foldertype_id, organization_id, key)`
**Type**: Compound ascending, sparse
**Options**: `{ background: true, sparse: true }`
**Purpose**: Queries filtered by organization (organization_id is optional)

```javascript
db.folderkeys.createIndex(
  { foldertype_id: 1, organization_id: 1, key: 1 },
  { name: "organization", background: true, sparse: true }
)
```

### 4. CUBA UUID Index

**Name**: `cubaId`
**Fields**: `(cuba_id)`
**Type**: Unique ascending
**Options**: `{ background: true, unique: true }`
**Purpose**: Lookup by original CUBA entity ID for backwards compatibility

```javascript
db.folderkeys.createIndex(
  { cuba_id: 1 },
  { name: "cubaId", background: true, unique: true }
)
```

### 5. Migration Status Index

**Name**: `migrationStatus`
**Fields**: `(migrated_from_sql)`
**Type**: Ascending with partial filter
**Options**: `{ background: true, partialFilterExpression: { migrated_from_sql: { $exists: true } } }`
**Purpose**: Track migration progress and identify migrated records

```javascript
db.folderkeys.createIndex(
  { migrated_from_sql: 1 },
  {
    name: "migrationStatus",
    background: true,
    partialFilterExpression: { migrated_from_sql: { $exists: true } }
  }
)
```

## Database-Per-Archive Pattern

### Tenant Isolation

- **No TENANT_ID field**: Database name serves as tenant context
- **Separate databases**: Each archive/tenant has its own MongoDB database
- **Example databases**:
  - `archive1` - Contains folderkeys for archive1 tenant
  - `archive2` - Contains folderkeys for archive2 tenant
  - `customer_archive` - Contains folderkeys for customer_archive tenant

### Benefits

1. **Natural isolation**: Complete data separation at database level
2. **Improved performance**: Smaller indexes, faster queries
3. **Scalability**: Can distribute databases across MongoDB shards
4. **Simplified queries**: No need to filter by TENANT_ID
5. **Security**: Database-level access control

## Data Transformation from SQL Server

### SQL Server Schema (Source)

```sql
Table: WFMARCHIVE_FOLDER_KEYS
Columns:
  - ID (UNIQUEIDENTIFIER, PRIMARY KEY)
  - TENANT_ID (VARCHAR)
  - FOLDERTYPE_ID (UNIQUEIDENTIFIER, FK)
  - ORGANIZATION_ID (UNIQUEIDENTIFIER, FK, NULL)
  - KEY_ (VARCHAR, NOT NULL)
  - DESCRIPTION (VARCHAR, NULL)
  - VERSION (INT)
  - CREATE_TS (DATETIME)
  - CREATED_BY (VARCHAR)
  - UPDATE_TS (DATETIME)
  - UPDATED_BY (VARCHAR)

Index: IDX_WFMARCHIVE_FOLDER_KEYS_UNQ
       UNIQUE (TENANT_ID, FOLDERTYPE_ID, ORGANIZATION_ID, KEY_)
```

### Mapping Rules

| SQL Server Field | MongoDB Field | Transformation |
|------------------|---------------|----------------|
| ID | cuba_id | Direct copy (UUID to String) |
| TENANT_ID | (database name) | Database selection, not stored in document |
| FOLDERTYPE_ID | foldertype_id | Direct copy (UUID to String) |
| FOLDERTYPE.NAME | foldertype_name | **Denormalized** from Foldertype entity |
| ORGANIZATION_ID | organization_id | Direct copy (UUID to String), nullable |
| ORGANIZATION.NAME | organization_name | **Denormalized** from Organization entity, nullable |
| ORGANIZATION.EXTERNALKEY | organization_externalkey | **Denormalized** from Organization entity, nullable |
| KEY_ | key | Direct copy |
| DESCRIPTION | description | Direct copy, nullable |
| VERSION | version | Direct copy |
| CREATE_TS | create_ts | Convert to ISODate |
| CREATED_BY | created_by | Direct copy |
| UPDATE_TS | update_ts | Convert to ISODate |
| UPDATED_BY | updated_by | Direct copy |
| (n/a) | migrated_from_sql | Set to `true` for migrated records |
| (n/a) | migration_date | Set to current timestamp during migration |

## Denormalization Strategy

### Why Denormalize?

MongoDB is a document database optimized for read performance. Denormalizing frequently accessed data reduces the need for joins (which don't exist in MongoDB) and improves query performance.

### Denormalized Fields

1. **foldertype_name**: Avoids lookup to Foldertype entity for display
2. **organization_name**: Avoids lookup to Organization entity for display
3. **organization_externalkey**: Provides additional organization context

### Keeping Denormalized Data Updated

When source entities (Foldertype, Organization) are updated:
- A separate service will update denormalized data in MongoDB
- This is handled outside the scope of the initial migration
- Updates are eventual consistency (acceptable for this use case)

## Query Patterns

### Example Queries

#### 1. Find all keys for a foldertype

```javascript
db.folderkeys.find(
  { foldertype_id: "abc123-def456-..." }
).sort({ key: 1 })
```

#### 2. Find keys with LIKE pattern matching

```javascript
db.folderkeys.find({
  foldertype_id: "abc123-def456-...",
  key: { $regex: /pattern/, $options: "i" }
})
```

#### 3. Paginated query

```javascript
db.folderkeys.find(
  { foldertype_id: "abc123-def456-..." }
)
.sort({ key: 1 })
.skip(0)
.limit(100)
```

#### 4. Count matching records

```javascript
db.folderkeys.countDocuments({
  foldertype_id: "abc123-def456-...",
  key: { $regex: /pattern/, $options: "i" }
})
```

#### 5. Find by CUBA UUID

```javascript
db.folderkeys.findOne({
  cuba_id: "abc123-def456-..."
})
```

#### 6. Find by organization

```javascript
db.folderkeys.find({
  foldertype_id: "abc123-def456-...",
  organization_id: "xyz789-uvw012-..."
}).sort({ key: 1 })
```

## Data Consistency

### Unique Constraints

MongoDB enforces uniqueness only through the `cubaId` index. The SQL Server unique constraint `(TENANT_ID, FOLDERTYPE_ID, ORGANIZATION_ID, KEY_)` is enforced at the application level in MongoDB:

- **TENANT_ID**: Enforced by database separation
- **FOLDERTYPE_ID + KEY**: Enforced in application logic during insert/update
- **ORGANIZATION_ID**: Optional, enforced in application logic

### Optimistic Locking

The `version` field provides optimistic locking:
1. Read document and note current version
2. Update document with: `{ $set: { ...fields }, $inc: { version: 1 } }`
3. Include version in query: `{ cuba_id: "...", version: currentVersion }`
4. If no document is modified, version conflict occurred

### Soft Deletes

Following the existing pattern in MongoService for document soft deletes:
- Add `deleted: true` flag
- Add `deleted_by` and `deleted_date` fields
- Filter out deleted documents in queries: `{ deleted: { $ne: true } }`

## Storage Estimates

### Document Size

- Average document size: ~300 bytes
- Total documents: 120 million
- Total collection size: ~36 GB (uncompressed)
- Index size: ~15 GB (estimated)
- **Total database footprint per archive**: ~51 GB

### Growth Rate

- Assuming 1% growth per month: ~1.2M new documents/month
- Additional storage per month: ~360 MB
- Index growth: ~150 MB/month

## Performance Characteristics

### Query Performance Targets

- Primary lookup (foldertype_id + key): < 10ms
- Paginated queries: < 100ms
- Count queries: < 50ms
- LIKE pattern matching: < 200ms
- Index hit ratio: > 99%

### Index Maintenance

- Indexes built with `background: true` to avoid blocking
- Index fragmentation monitored monthly
- Rebuild indexes if fragmentation > 30%

## Backup and Recovery

### Backup Strategy

- MongoDB native backups using mongodump/mongorestore
- Point-in-time recovery with oplog
- Backup retention: 30 days
- Backup frequency: Daily

### Recovery Procedures

1. **Full recovery**: Restore entire database from backup
2. **Partial recovery**: Restore specific collection
3. **Rollback**: SQL Server table retained for 6 months as backup

## Monitoring

### Key Metrics

- Document count per database
- Index usage statistics (`$indexStats`)
- Query performance (slow query log > 100ms)
- Storage utilization
- Migration progress (documents migrated vs. total)

### Alerts

- Slow queries (> 500ms)
- High storage growth (> 10% per month)
- Index hit ratio < 95%
- Failed write operations

## Security

### Access Control

- Database-level user permissions
- Read-only users for reporting
- Write permissions for application service account
- Admin permissions for maintenance

### Data Encryption

- Encryption at rest (MongoDB feature)
- Encryption in transit (TLS)
- Field-level encryption for sensitive data (if needed)

## Compliance and Auditing

### Audit Trail

- All changes tracked via audit fields (created_by, updated_by, etc.)
- Migration date tracked for compliance
- Delete operations soft-delete with audit fields

### GDPR Considerations

- Personal data minimization (no sensitive data in keys or descriptions)
- Right to erasure: Implement hard delete capability
- Data portability: Export to JSON/CSV format

---

**Document Version**: 1.0
**Last Updated**: 2025-10-10
**Author**: Database Engineer
**Status**: Approved for Implementation
