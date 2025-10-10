# Spec Requirements: FolderKeys MongoDB Migration

## Initial Description

Migrate the FolderKeys entity from SQL Server to MongoDB to reduce database load and improve performance. This is a
prioritized item from the product roadmap.

Context from the codebase:

- WFM Archive currently uses a hybrid storage approach with SQL Server for metadata and MongoDB for document storage
- FolderKeys is currently stored in SQL Server
- The goal is to migrate FolderKeys content to MongoDB to reduce SQL Server load
- This aligns with the existing architecture pattern of using MongoDB for high-volume data

## Requirements Discussion

### First Round Questions

**Q1:** I assume you want to maintain the current service interfaces for FolderKeys to minimize changes to dependent
code. Is that correct, or should we redesign the interfaces for MongoDB optimization?
**Answer:** Maintain current interfaces

**Q2:** I'm thinking we should use a phased migration approach where both databases run in parallel temporarily before
cutting over. Should we do this phased approach or a direct cutover migration?
**Answer:** Phased approach

**Q3:** I assume we're dealing with millions of FolderKeys records based on typical archive usage. Is that correct?
What's the approximate data volume?
**Answer:** 120 million records

**Q4:** For caching, I'm thinking we should leverage MongoDB's built-in caching rather than keeping Caffeine cache for
FolderKeys. Should we remove the Caffeine cache layer or maintain it?
**Answer:** Use MongoDB caching

**Q5:** I assume we'll need compound indexes in MongoDB similar to the SQL Server indexes on FolderKeys. Should we
mirror the existing SQL index strategy or optimize differently for MongoDB?
**Answer:** Mirror SQL indexes but exclude TENANT_ID and exclude archive

**Q6:** For the migration period, I'm thinking we need a hybrid entity that can read/write to both databases. Is that
correct, or should we handle this differently?
**Answer:** Hybrid entity approach

**Q7:** I assume we need data verification and rollback capabilities during migration. Should we build specific
verification tooling or rely on standard migration practices?
**Answer:** Nothing special needed

**Q8:** Is there anything specific we should explicitly exclude from this migration scope?
**Answer:** No exclusions

### Existing Code to Reference

No similar existing features identified for reference, but we do have a MongoDbService which reads and writes to
MongoDb. Please reuse that

### Follow-up Questions

**Follow-up 1:** For the phased migration of 120 million records, how should we handle the migration execution? Should
we:

- Run migration in batches (if so, what batch size?)
- Run during maintenance windows or continuously?
- Support resume capability if migration is interrupted?
  **Answer:**
- 10,000 records per batch
- Run during nights only
- Must be resumable if interrupted

**Follow-up 2:** When you say "exclude TENANT_ID and exclude archive" for MongoDB indexes, could you clarify? In
MongoDB's document structure, will we:

- Not include TENANT_ID field at all in documents?
- Include it but not index on it?
- Use database-level separation instead (one database per tenant/archive)?
  **Answer:** In MongoDB, the database is equivalent to the archive (so "no archive" means the database itself
  represents the archive context)

**Follow-up 3:** For the hybrid entity approach during migration, what's the preferred transition strategy?

- Write to both, read from SQL (then switch reads to MongoDB when ready)?
- Write to both, read from MongoDB (with SQL fallback)?
- Gradual transition by record ID ranges?
  **Answer:** Dual-write approach: Write to both SQL and MongoDB, read from SQL initially. When all records have been
  migrated, stop writing to SQL entities and read only from MongoDB

**Follow-up 4:** Regarding "use MongoDB caching" - MongoDB has query result caching and WiredTiger cache. Should we:

- Rely on MongoDB defaults?
- Configure specific cache sizes or TTL?
- Implement application-level result caching?
  **Answer:** No specific MongoDB caching configuration needed

**Follow-up 5:** For performance validation, what are the success criteria? Should we measure:

- Query response time improvements (target %)?
- SQL Server load reduction metrics?
- Specific operation benchmarks?
  **Answer:** 50% faster query response time, 50% SQL Server load reduction

## Visual Assets

### Files Provided:

No visual assets provided.

### Visual Insights:

N/A - This is a backend migration with no UI/visual changes involved.

## Requirements Summary

### Functional Requirements

#### Core Migration Functionality

- Migrate 120 million FolderKeys records from SQL Server to MongoDB
- Maintain existing service interfaces unchanged to ensure compatibility
- Implement phased migration with dual-write capability
- Support batch processing of 10,000 records per batch
- Execute migration during nighttime maintenance windows only
- Provide resume capability for interrupted migrations

#### Data Management Strategy

- Implement hybrid entity supporting both SQL and MongoDB operations
- Initial phase: Write to both databases, read from SQL Server
- Post-migration: Read exclusively from MongoDB, cease SQL writes
- Maintain data consistency during dual-write period
- No special verification tooling required beyond standard practices

#### Database Architecture

- Utilize MongoDB's database-per-archive model (database = archive context)
- Remove TENANT_ID field as it's implicit in database separation
- Implement document structure optimized for MongoDB storage
- Maintain backward compatibility with existing service contracts

### Non-Functional Requirements

#### Performance Requirements

- Achieve 50% improvement in query response times
- Reduce SQL Server load by 50%
- Process batches of 10,000 records efficiently
- Minimize impact on production systems during migration

#### Operational Requirements

- Migration must run only during nighttime windows
- Support graceful interruption and resume
- Track migration progress and state
- Provide rollback capability if issues arise

#### Scalability Requirements

- Handle 120 million records without degradation
- Support concurrent read operations during migration
- Scale horizontally with MongoDB architecture

### Reusability Opportunities

Based on the existing codebase patterns:

- **DocumentMigrationServiceBean**: Reference for batch migration patterns and S3 migration logic
- **MongoService**: Existing MongoDB integration patterns and connection management
- **SqlDataService**: HikariCP connection pooling patterns for optimized database access
- **AmazonS3Service**: Migration state tracking and resume capabilities
- **Caffeine cache removal**: Similar to how document storage moved away from SQL caching

### Scope Boundaries

**In Scope:**

- Complete migration of FolderKeys entity data
- Hybrid entity implementation for transition period
- Service interface compatibility layer
- Batch migration tooling with resume capability
- MongoDB index creation and optimization
- Removal of Caffeine cache for FolderKeys
- Performance validation and metrics

**Out of Scope:**

- UI or visual changes (no frontend modifications)
- Changes to other entities or services
- Custom verification tooling (use standard practices)
- Real-time/continuous migration (nights only)
- Tenant_ID field migration (implicit in DB structure)

### Technical Considerations

#### Integration Points

- Maintain compatibility with existing FolderKeys service consumers
- Preserve CUBA Platform entity relationships
- Ensure workflow engine continues functioning
- Keep external API contracts unchanged

#### Migration Architecture

- Use MongoDB Java Driver 4.3.4 for connectivity
- Implement connection pooling for batch operations
- Track migration state in persistent storage
- Use database-level locking for consistency

#### Index Strategy

- Mirror existing SQL Server indexes in MongoDB
- Exclude TENANT_ID from index definitions
- Create compound indexes for common query patterns
- Monitor index performance post-migration

#### Caching Strategy

- Remove Caffeine cache layer for FolderKeys
- Rely on MongoDB's WiredTiger storage engine cache
- No custom cache configuration required
- Let MongoDB handle query result caching

#### Data Model Transformation

- Convert SQL relational model to MongoDB document model
- Preserve all existing field mappings
- Optimize nested structures for document storage
- Maintain data type compatibility

## Success Metrics

1. **Migration Completion**: All 120 million records successfully migrated
2. **Performance Improvement**: 50% faster query response times achieved
3. **Load Reduction**: SQL Server load reduced by 50%
4. **Zero Downtime**: No production impact during migration windows
5. **Data Integrity**: 100% data consistency between source and target
6. **Service Continuity**: No breaking changes to dependent systems