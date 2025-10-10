# FolderKeys Migration - Execution Runbook

## Purpose
This runbook provides instructions for executing the initial batch migrations of FolderKeys records from SQL Server to MongoDB. This runbook should be used after successful deployment of dual-write mode.

## Prerequisites
- Dual-write mode deployed and operational (see deployment-runbook.md)
- 24-hour monitoring period completed successfully
- No outstanding issues from dual-write deployment
- Migration window scheduled and approved
- JMX access to production servers
- Monitoring dashboards configured and accessible

## Risk Assessment
**Risk Level:** Low
**Impact:** Low (Background process, no user impact)
**Probability:** Low (Migration process extensively tested)
**Mitigation:** Automatic pause on errors, manual stop via JMX

## Pre-Execution Checklist

### 1. Verify System Health
- [ ] SQL Server health normal (CPU < 70%, no alerts)
- [ ] MongoDB health normal (all nodes up, CPU < 70%)
- [ ] Application servers healthy (no errors in last 24 hours)
- [ ] Network connectivity stable
- [ ] Sufficient storage space on MongoDB (100GB+ free per database)
- [ ] Dual-write operational (no errors in last 24 hours)

### 2. Verify Configuration
Check configuration via JMX (`FolderKeysMigrationConfig`):

```
Expected Configuration:
- enabled: true (will be set in step below)
- readSource: SQL
- writeMode: DUAL_WRITE
- batchSize: 10000
- startHour: 22 (10 PM)
- endHour: 6 (6 AM)
- pauseOnError: true
- verifyAfterBatch: false
```

### 3. Baseline Metrics
Capture pre-migration metrics:
- SQL Server CPU and memory usage
- MongoDB CPU and memory usage
- Current record counts:
  ```sql
  SELECT DATABASE_NAME, COUNT(*) as RECORD_COUNT
  FROM WFMARCHIVE_FOLDER_KEYS
  GROUP BY TENANT_ID
  ```

### 4. Communication
- [ ] Notify operations team of migration start
- [ ] Ensure on-call engineer available during first night
- [ ] Stakeholders aware of migration timeline

## Execution Steps

### Phase 1: Enable Migration (5 minutes)

**Timing:** Just before migration window (e.g., 21:50 if window starts at 22:00)

1. **Enable Migration via JMX**

   Connect to JMX console:
   - Navigate to: `wfmarchive -> folderKeysMigrationConfig`
   - Execute operation: `setEnabled(true)`
   - Verify: Execute `getConfigurationSummary()`

   Expected response:
   ```
   FolderKeys Migration Configuration:
   ===================================
   Enabled: true
   Read Source: SQL
   Write Mode: DUAL_WRITE
   Batch Size: 10000
   Execution Window: 22:00 - 6:00
   Pause On Error: true
   Verify After Batch: false
   ```

2. **Verify Scheduled Task Will Execute**

   Check application logs:
   ```bash
   tail -f /path/to/logs/app.log | grep -i "FolderKeysMigrationTask"
   ```

   Wait for scheduled task to trigger (runs every 30 minutes).
   You should see:
   ```
   INFO - FolderKeys migration scheduled task executing...
   INFO - No active FolderKeys migrations found. Starting new migration for all databases.
   INFO - Starting FolderKeys migration for all databases with batch size: 10000
   ```

### Phase 2: Monitor First Batch (30 minutes)

**Critical Monitoring Period**

1. **Watch Application Logs**

   Monitor for migration progress:
   ```bash
   tail -f /path/to/logs/app.log | grep -i "folderkeys\|migration"
   ```

   Look for:
   - "Starting migration for database: [database_name]"
   - "Batch X completed: migrated Y records, Z failed"
   - "Migration progress: X/Y records (Z%)"
   - Any ERROR messages

2. **Monitor System Performance**

   Check every 5 minutes:
   - SQL Server CPU usage (should be < 80%)
   - MongoDB CPU usage (should be < 80%)
   - Application server memory (no memory leaks)
   - Network throughput (monitor for saturation)

3. **Check Migration Status via JMX**

   Use `FolderKeysMigrationControl` JMX bean:
   ```
   Operation: getAllMigrationsStatus()
   ```

   Expected response for first batch:
   ```
   FolderKeys Migrations Status
   ============================

   Migration Progress for Database: [database_name]
     Status: RUNNING
     Total: [total_records] records
     Migrated: [migrated_records] records
     Failed: 0 records
     Progress: X.XX%
     Start Time: 2025-10-10 22:00:15
     Elapsed Time: 0h 25m
   ```

4. **Verify Batch Processing Performance**

   Target: < 5 minutes per 10,000 records

   If batch processing is slower:
   - Check SQL Server query performance
   - Check MongoDB write performance
   - Check network latency
   - Consider adjusting batch size

### Phase 3: Overnight Monitoring (8 hours)

**Automated Monitoring with Periodic Checks**

1. **Set Up Automated Alerts**

   Configure alerts for:
   - Migration stalled (no progress for 1 hour)
   - High error rate (> 1% of records)
   - System resource exhaustion (CPU > 90%, memory > 95%)
   - MongoDB connection failures

2. **Periodic Manual Checks** (Every 2 hours)

   Check migration progress:
   ```
   JMX Operation: getAllMigrationsStatus()
   ```

   Verify:
   - Migrations progressing normally
   - Error rate < 1%
   - System resources acceptable
   - No application errors

3. **Monitor Migration Rate**

   Expected throughput: ~2.4 million records per night (8 hours)

   Calculate current rate:
   ```
   Records per hour = (Migrated Records) / (Elapsed Hours)
   Expected completion = (Total Records - Migrated Records) / (Records per hour) / 24
   ```

4. **Check for Time Window Compliance**

   Migration should:
   - Only run between startHour and endHour (22:00 - 06:00)
   - Automatically pause at 06:00
   - Resume at 22:00 next day

### Phase 4: Morning Verification (15 minutes)

**Timing:** First thing in the morning (around 08:00 - 09:00)

1. **Verify Migration Paused**

   Check migration status:
   ```
   JMX Operation: getAllMigrationsStatus()
   ```

   Expected: All migrations should be in PAUSED state

2. **Review Night's Progress**

   Capture metrics:
   - Total records migrated
   - Number of batches completed
   - Error count and error rate
   - Average batch processing time
   - Total elapsed time

   Example log analysis:
   ```bash
   grep "Batch completed" /path/to/logs/app.log | wc -l  # Count batches
   grep "ERROR.*FolderKeys" /path/to/logs/app.log | wc -l  # Count errors
   ```

3. **Data Consistency Spot Check**

   Verify random sample:
   ```sql
   -- SQL: Get random record
   SELECT TOP 1 * FROM WFMARCHIVE_FOLDER_KEYS
   WHERE TENANT_ID = '[tenant_id]'
   ORDER BY NEWID()
   ```

   ```javascript
   // MongoDB: Verify same record exists
   db.folderkeys.findOne({cuba_id: "[record_id]"})
   ```

   Compare key fields: key, description, foldertype_id, organization_id

4. **Document Progress**

   Record in migration tracking sheet:
   - Date: 2025-10-10
   - Records Migrated: [count]
   - Error Rate: [percentage]
   - Average Batch Time: [minutes]
   - Issues Encountered: [none/description]
   - Overall Status: [on-track/delayed/issues]

## Troubleshooting

### Issue: Migration Not Starting

**Symptoms:** No log entries after enabling migration

**Diagnosis:**
1. Check configuration: `getConfigurationSummary()` via JMX
2. Verify current time is within execution window
3. Check for existing RUNNING migrations blocking new execution

**Resolution:**
1. Confirm `enabled = true`
2. Wait for next scheduled task trigger (every 30 minutes)
3. If still not starting, manually trigger via JMX:
   ```
   Operation: startAllDatabasesMigration()
   ```

### Issue: High Error Rate

**Symptoms:** Error rate > 1% of records

**Diagnosis:**
1. Check application logs for error patterns
2. Review failed records in migration status
3. Check SQL Server connectivity
4. Check MongoDB connectivity

**Resolution:**
1. If `pauseOnError = true`, migration will auto-pause
2. Investigate root cause from logs
3. Fix underlying issue (e.g., network, permissions)
4. Resume migration via JMX:
   ```
   Operation: resumeMigration("[database_name]")
   ```

### Issue: Slow Batch Processing

**Symptoms:** Batch processing time > 5 minutes per 10,000 records

**Diagnosis:**
1. Check SQL Server query performance
2. Check MongoDB write performance
3. Check network latency
4. Review connection pool utilization

**Resolution:**
1. Reduce batch size via JMX:
   ```
   Operation: setBatchSize(5000)
   ```
2. Monitor next batch processing time
3. Adjust batch size up/down as needed
4. Document optimal batch size for future runs

### Issue: Migration Stalled

**Symptoms:** No progress for > 1 hour

**Diagnosis:**
1. Check migration status: `getMigrationProgress("[database_name]")`
2. Check application logs for exceptions
3. Check system resources (CPU, memory, disk)
4. Check database connectivity

**Resolution:**
1. Pause migration: `pauseMigration("[database_name]")`
2. Investigate root cause
3. Fix issue (restart app, restart DB, clear resources)
4. Resume migration: `resumeMigration("[database_name]")`

### Issue: Out of Time Window

**Symptoms:** Migration running past endHour

**Diagnosis:**
1. Check time window configuration
2. Verify scheduled task is honoring time window
3. Check if manual migration was started via JMX

**Resolution:**
1. Immediately pause migration:
   ```
   Operation: pauseMigration("[database_name]")
   ```
2. Verify configuration correct
3. Migration will auto-resume next night

## Manual Control Operations

### Stop All Migrations
```
JMX Bean: FolderKeysMigrationControl
Operation: stopMigration("[database_name]")
Repeat for each database
```

### Resume Specific Migration
```
JMX Bean: FolderKeysMigrationControl
Operation: resumeMigration("[database_name]")
```

### Check Progress
```
JMX Bean: FolderKeysMigrationControl
Operation: getMigrationProgress("[database_name]")
```

### Estimate Time Remaining
```
JMX Bean: FolderKeysMigrationControl
Operation: getEstimatedTimeRemaining()
```

## Success Criteria

### First Night Success
- [ ] Migration started automatically at configured time
- [ ] At least 1 complete batch processed (10,000 records)
- [ ] Error rate < 1%
- [ ] Batch processing time < 5 minutes per 10K records
- [ ] Migration paused automatically at endHour
- [ ] No system performance issues
- [ ] No user-reported issues

### Ongoing Success (Daily Verification)
- [ ] Migration resumes automatically each night
- [ ] Progress rate: ~2.4M records per 8-hour window
- [ ] Error rate remains < 1%
- [ ] System performance remains acceptable
- [ ] Data consistency spot checks pass

## Next Steps

After successful first night:
1. Monitor daily progress per Monitoring Runbook
2. Adjust batch size or execution window if needed
3. Continue until 100% of records migrated
4. Proceed to Read Cutover phase (when migration 100% complete)

## Contacts

- **Operations Lead:** [Name, Phone, Email]
- **DBA Team:** [Name, Phone, Email]
- **Development Lead:** [Name, Phone, Email]
- **On-Call Engineer:** [Name, Phone, Email]

## Document History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2025-10-10 | API Engineer | Initial version |
