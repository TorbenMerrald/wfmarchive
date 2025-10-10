# FolderKeys Migration - Deployment Runbook

## Purpose
This runbook provides step-by-step instructions for deploying the hybrid service to production and enabling dual-write mode. This is the first operational phase of the FolderKeys MongoDB migration.

## Prerequisites
- All Task Groups 1-5 completed and tested in staging
- MongoDB infrastructure operational and accessible
- Staging environment testing completed successfully
- Rollback plan reviewed and understood
- Monitoring and alerting configured
- Change management approval obtained

## Risk Assessment
**Risk Level:** Medium
**Impact:** Medium (Potential performance impact on writes)
**Probability:** Low (Extensively tested in staging)
**Mitigation:** Rollback to SQL-only writes within 5 minutes if issues detected

## Pre-Deployment Checklist

### 1. Verify Prerequisites
- [ ] All tests passing in staging environment
- [ ] MongoDB cluster health confirmed (all nodes up, no alerts)
- [ ] SQL Server health confirmed (no performance issues)
- [ ] Network connectivity verified (app servers to MongoDB)
- [ ] Sufficient storage space on MongoDB (at least 100GB free per database)
- [ ] Backup of current app.properties configuration
- [ ] JMX access to production servers verified
- [ ] Monitoring dashboards accessible

### 2. Verify Current Configuration
Check current configuration via JMX or app.properties:

```properties
wfmarchive.migration.folderkeys.enabled = false
wfmarchive.migration.folderkeys.readSource = SQL
wfmarchive.migration.folderkeys.writeMode = SQL_ONLY
wfmarchive.migration.folderkeys.batchSize = 10000
wfmarchive.migration.folderkeys.startHour = 22
wfmarchive.migration.folderkeys.endHour = 6
```

### 3. Communication
- [ ] Notify operations team of deployment window
- [ ] Notify stakeholders of deployment (no expected downtime)
- [ ] Have rollback team on standby

## Deployment Steps

### Phase 1: Deploy Application Code (15 minutes)

**Timing:** During low-traffic period (recommended: early morning or late evening)

1. **Build and Package Application**
   ```bash
   cd /path/to/wfmarchive
   ./gradlew clean buildWar
   ```

2. **Stop Application Servers** (if restart required)
   ```bash
   # For each application server
   /path/to/tomcat/bin/shutdown.sh
   ```

3. **Deploy WAR File**
   ```bash
   # Backup current deployment
   cp /path/to/tomcat/webapps/app.war /path/to/backups/app.war.backup

   # Deploy new WAR
   cp build/distributions/app.war /path/to/tomcat/webapps/
   ```

4. **Start Application Servers**
   ```bash
   # For each application server
   /path/to/tomcat/bin/startup.sh
   ```

5. **Verify Application Startup**
   - Check application logs for errors: `tail -f /path/to/logs/app.log`
   - Verify all beans initialized successfully
   - Confirm JMX beans accessible: `wfmarchive_FolderKeysMigrationControl`, `wfmarchive_FolderKeysMigrationConfig`

### Phase 2: Enable Dual-Write Mode (5 minutes)

**Note:** This step can be done dynamically via JMX without restart

**Option A: Via JMX Console (Recommended)**

1. Connect to JMX console (e.g., JConsole, VisualVM)
2. Navigate to: `wfmarchive -> folderKeysMigrationConfig`
3. Execute operation: `enableDualWrite()`
4. Verify operation success: Check return message
5. Confirm configuration: Execute `getConfigurationSummary()`

Expected response:
```
Successfully enabled dual-write mode (writes to both SQL and MongoDB)

FolderKeys Migration Configuration:
===================================
Enabled: false
Read Source: SQL
Write Mode: DUAL_WRITE
Batch Size: 10000
Execution Window: 22:00 - 6:00
Pause On Error: true
Verify After Batch: false
```

**Option B: Via Application Properties (Requires Restart)**

1. Edit `app.properties`:
   ```properties
   wfmarchive.migration.folderkeys.writeMode = DUAL_WRITE
   ```

2. Restart application servers (see Phase 1 steps 2-4)

### Phase 3: Verification (15 minutes)

1. **Verify Dual-Write Functionality**

   Test creating a new FolderKey:
   - Create FolderKey via UI or API
   - Verify record exists in SQL Server:
     ```sql
     SELECT TOP 1 * FROM WFMARCHIVE_FOLDER_KEYS
     ORDER BY CREATE_TS DESC
     ```
   - Verify record exists in MongoDB:
     ```javascript
     db.folderkeys.findOne({}, {sort: {create_ts: -1}})
     ```
   - Confirm field values match between SQL and MongoDB

2. **Monitor Application Logs**

   Check for dual-write errors:
   ```bash
   tail -f /path/to/logs/app.log | grep -i "folderkey\|dual-write\|mongodb"
   ```

   Look for:
   - Successful MongoDB writes
   - No MongoDB connection errors
   - No exceptions during write operations

3. **Check Performance Metrics**

   Monitor for 15-30 minutes:
   - SQL Server write latency (should remain unchanged)
   - MongoDB write latency (should be < 50ms)
   - Application response times (should remain acceptable)
   - No increase in error rates

4. **Verify JMX Monitoring**

   Use `FolderKeysMigrationControl` JMX bean:
   ```
   Operation: getConfigurationSummary()
   Verify: writeMode = DUAL_WRITE
   ```

## Post-Deployment Verification

### Immediate Verification (First Hour)

- [ ] No application errors in logs
- [ ] Dual-write operations completing successfully
- [ ] SQL Server performance normal
- [ ] MongoDB performance normal
- [ ] No user-reported issues
- [ ] Response times acceptable

### Extended Monitoring (First 24 Hours)

- [ ] Monitor error rates (target: < 0.01%)
- [ ] Monitor write performance (SQL and MongoDB)
- [ ] Check MongoDB collection growth
- [ ] Verify data consistency (sample verification)
- [ ] Monitor application memory usage
- [ ] Monitor connection pool utilization

### Consistency Check (After 24 Hours)

Run sample verification:
```sql
-- Count records created in last 24 hours (SQL)
SELECT COUNT(*) FROM WFMARCHIVE_FOLDER_KEYS
WHERE CREATE_TS > DATEADD(hour, -24, GETDATE())
```

```javascript
// Count records created in last 24 hours (MongoDB)
db.folderkeys.count({
  create_ts: {$gte: new Date(Date.now() - 24*60*60*1000)}
})
```

Counts should match exactly.

## Rollback Procedure

### When to Rollback
- MongoDB connection failures > 10 per hour
- Dual-write error rate > 1%
- Application performance degradation > 20%
- User-impacting errors reported
- Any critical production issue

### Rollback Steps (5 minutes)

1. **Disable Dual-Write via JMX**
   - Connect to JMX console
   - Navigate to: `wfmarchive -> folderKeysMigrationConfig`
   - Execute operation: `setWriteMode("SQL_ONLY")`
   - Verify: Execute `getConfigurationSummary()`

2. **Verify Rollback**
   - Confirm writes going only to SQL Server
   - Check application logs for confirmation
   - Verify no MongoDB write attempts

3. **Notify Teams**
   - Alert operations team of rollback
   - Notify stakeholders
   - Document rollback reason

4. **Post-Rollback Actions**
   - Investigate root cause
   - Fix issues in staging environment
   - Plan re-deployment

## Success Criteria

- [ ] Application deployed successfully with no errors
- [ ] Dual-write mode enabled and operational
- [ ] All writes going to both SQL Server and MongoDB
- [ ] No performance degradation observed
- [ ] No increase in error rates
- [ ] Data consistency verified
- [ ] Monitoring and alerting operational
- [ ] Team confident in system stability

## Next Steps

After successful deployment and 24-hour monitoring period:
1. Proceed to Execution Runbook (execute-initial-batch-migrations.md)
2. Begin scheduled batch migration during nighttime window
3. Continue daily monitoring per Monitoring Runbook

## Contacts

- **Operations Lead:** [Name, Phone, Email]
- **DBA Team:** [Name, Phone, Email]
- **Development Lead:** [Name, Phone, Email]
- **On-Call Engineer:** [Name, Phone, Email]

## Document History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2025-10-10 | API Engineer | Initial version |

