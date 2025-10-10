# FolderKeys Migration - Monitoring Runbook

## Purpose
This runbook provides daily monitoring procedures for tracking ongoing FolderKeys migration progress, identifying issues early, and ensuring successful completion of the 120 million record migration.

## Prerequisites
- Initial batch migration executed successfully
- Migration running in automated nightly mode
- Monitoring dashboards configured
- JMX access available
- Alert system operational

## Daily Monitoring Schedule

### Morning Check (09:00 - 10:00)
**Duration:** 15 minutes
**Frequency:** Daily during migration period

### Evening Pre-Check (21:00 - 21:30)
**Duration:** 10 minutes
**Frequency:** Daily before migration window

### Night Spot Check (00:00 - 01:00)
**Duration:** 5 minutes
**Frequency:** Optional, if available

## Morning Check Procedure

### 1. Verify Migration Status (5 minutes)

**Check Migration Progress via JMX:**

```
JMX Bean: FolderKeysMigrationControl
Operation: getAllMigrationsStatus()
```

Document the following for each database:
- Status (should be PAUSED)
- Total records
- Migrated records
- Failed records
- Progress percentage

**Expected State:**
- All migrations in PAUSED status
- No ERROR status migrations
- Progress incrementing daily
- Error rate < 1%

### 2. Review Application Logs (5 minutes)

**Check for errors during last night's execution:**

```bash
# Check for errors
grep -i "ERROR.*FolderKeys" /path/to/logs/app.log | tail -50

# Check for warnings
grep -i "WARN.*FolderKeys" /path/to/logs/app.log | tail -50

# Check batch completions
grep "Batch.*completed" /path/to/logs/app.log | tail -20
```

**Red Flags:**
- Recurring ERROR messages
- MongoDB connection failures
- SQL Server connection failures
- Java heap space errors
- Unexpected exceptions

### 3. Calculate Migration Metrics (5 minutes)

**Daily Progress Tracking:**

Create or update tracking spreadsheet:

| Date | Database | Total Records | Migrated | Failed | Progress % | Records/Night | Est. Days Remaining |
|------|----------|---------------|----------|--------|------------|---------------|---------------------|
| 2025-10-10 | db1 | 50,000,000 | 2,400,000 | 150 | 4.80% | 2,400,000 | 20 |
| 2025-10-10 | db2 | 30,000,000 | 1,500,000 | 80 | 5.00% | 1,500,000 | 20 |
| 2025-10-10 | db3 | 40,000,000 | 2,000,000 | 200 | 5.00% | 2,000,000 | 20 |

**Calculations:**
```
Progress % = (Migrated Records / Total Records) * 100
Records per Night = Today's Migrated - Yesterday's Migrated
Days Remaining = (Total - Migrated) / Records per Night
Error Rate = (Failed Records / Migrated Records) * 100
```

**Target Metrics:**
- Records per night: ~2.4M per database (target)
- Error rate: < 1%
- Estimated completion: 50-60 days for 120M records

### 4. System Health Check (2 minutes)

**Check Resource Utilization:**

SQL Server:
- CPU usage (average over last 8 hours)
- Memory usage
- Disk I/O
- Connection pool utilization

MongoDB:
- CPU usage per node
- Memory usage per node
- Disk I/O per node
- Connection pool utilization
- Replication lag (if applicable)

Application Servers:
- JVM heap usage
- Connection pool stats
- Thread pool utilization

**Alert Thresholds:**
- CPU sustained > 80%: Investigate
- Memory > 90%: Immediate action required
- Disk I/O bottlenecks: Adjust batch size
- Connection pool exhausted: Investigate leaks

## Evening Pre-Check Procedure

### 1. Verify System Ready for Tonight's Run (5 minutes)

**Pre-Migration Checklist:**

- [ ] SQL Server healthy (CPU < 70%, no alerts)
- [ ] MongoDB healthy (all nodes up, CPU < 70%)
- [ ] Application servers healthy (no memory issues)
- [ ] Network connectivity stable
- [ ] No planned maintenance during migration window
- [ ] Sufficient disk space (MongoDB and SQL Server)
- [ ] Migration configuration still correct

**Check Configuration:**
```
JMX Bean: FolderKeysMigrationConfig
Operation: getConfigurationSummary()

Expected:
- enabled: true
- writeMode: DUAL_WRITE
- startHour: 22
- endHour: 6
- pauseOnError: true
```

### 2. Review Any Outstanding Issues (3 minutes)

- [ ] Any failed migrations from previous nights?
- [ ] Any recurring errors to address?
- [ ] Any performance adjustments needed?
- [ ] Any alerts from monitoring system?

If issues found:
- Document in issue log
- Assess impact on tonight's run
- Take corrective action if needed
- Consider pausing migration if critical issue

### 3. Prepare for Night Run (2 minutes)

- [ ] On-call engineer aware of migration schedule
- [ ] Alert system confirmed operational
- [ ] Rollback procedures reviewed (if first few nights)
- [ ] Escalation contacts available

## Night Spot Check Procedure

**Optional Check (if someone is available):**

### Quick Status Check (5 minutes)

Around midnight or 1 AM, verify migration running:

```
JMX Bean: FolderKeysMigrationControl
Operation: getAllMigrationsStatus()

Expected:
- Status: RUNNING for one or more databases
- Progress incrementing
- No errors in recent logs
```

Check application logs:
```bash
tail -100 /path/to/logs/app.log | grep -i "folderkeys"
```

If any issues detected:
- Alert on-call engineer
- Document in issue log
- Follow troubleshooting procedures

## Weekly Review Procedure

### Every Monday Morning (30 minutes)

**Comprehensive Weekly Review:**

### 1. Progress Summary
- Total records migrated this week across all databases
- Average records per night
- Trend analysis (accelerating/decelerating)
- Projected completion date update

### 2. Error Analysis
- Total errors this week
- Error rate trend
- Common error patterns
- Root cause analysis
- Corrective actions taken

### 3. Performance Review
- Average batch processing time
- System resource utilization trends
- Any performance degradation
- Optimization opportunities

### 4. Issues and Incidents
- Issues encountered this week
- Resolution time
- Impact assessment
- Lessons learned

### 5. Capacity Planning
- Storage consumption rate
- MongoDB disk space projections
- Connection pool adequacy
- Resource scaling needs

### 6. Stakeholder Update
Prepare summary for stakeholders:
- Overall progress (percentage)
- On track for completion date
- Any risks or concerns
- Required decisions or actions

## Alerting Rules

### Critical Alerts (Immediate Action Required)

**Migration Stalled**
- Trigger: No progress for 1 hour during migration window
- Action: Check logs, restart migration if needed
- Escalate: If cannot resolve in 15 minutes

**High Error Rate**
- Trigger: Error rate > 1% of records
- Action: Pause migration, investigate errors
- Escalate: If errors cannot be identified quickly

**System Resource Exhaustion**
- Trigger: CPU > 90% or Memory > 95% sustained for 15 minutes
- Action: Pause migration, investigate resource usage
- Escalate: If resource issue persists

**MongoDB Connection Failures**
- Trigger: > 10 connection failures per hour
- Action: Check MongoDB health, network connectivity
- Escalate: DBA team immediately

**SQL Server Connection Failures**
- Trigger: > 10 connection failures per hour
- Action: Check SQL Server health, connection pool
- Escalate: DBA team immediately

### Warning Alerts (Action Within 4 Hours)

**Slow Migration Rate**
- Trigger: Records per hour < 50% of target
- Action: Investigate performance bottleneck
- Consider: Adjusting batch size or time window

**Elevated Error Rate**
- Trigger: Error rate 0.5% - 1%
- Action: Review error patterns in logs
- Monitor: If rate continues to increase

**Resource Usage High**
- Trigger: CPU 70-90% or Memory 80-95%
- Action: Monitor closely, prepare to scale resources
- Consider: Reducing batch size

**Disk Space Warning**
- Trigger: < 50GB free space on MongoDB
- Action: Plan disk expansion
- Monitor: Daily space consumption rate

### Informational Alerts

**Daily Progress Report**
- Trigger: Every morning at 09:00
- Content: Yesterday's progress summary
- Distribution: Operations team, stakeholders

**Milestone Achievements**
- Trigger: 25%, 50%, 75%, 100% completion
- Content: Progress milestone reached
- Distribution: Project team, stakeholders

## Data Consistency Monitoring

### Daily Spot Checks

**Random Sample Verification:**

Select 10 random records created in the last 24 hours:

```sql
-- SQL Server
SELECT TOP 10 ID, TENANT_ID, KEY_, DESCRIPTION, FOLDERTYPE_ID
FROM WFMARCHIVE_FOLDER_KEYS
WHERE CREATE_TS > DATEADD(hour, -24, GETDATE())
ORDER BY NEWID()
```

For each record, verify in MongoDB:
```javascript
db.folderkeys.findOne({cuba_id: "[record_id]"})
```

Compare:
- Key fields match
- Denormalized fields correct
- Timestamps within acceptable range

**Expected:** 100% match rate

### Weekly Comprehensive Verification

**Full Count Verification:**

Every Friday, verify record counts:

```sql
-- SQL Server counts by tenant
SELECT TENANT_ID, COUNT(*) as SQL_COUNT
FROM WFMARCHIVE_FOLDER_KEYS
GROUP BY TENANT_ID
```

```javascript
// MongoDB counts by database
db.folderkeys.count()
```

For migrated databases:
- SQL_COUNT should equal MongoDB count
- Any discrepancies require investigation

**If Discrepancies Found:**
1. Document the discrepancy
2. Use verification JMX operation:
   ```
   Operation: verifyMigration("[database_name]")
   ```
3. Review detailed discrepancy report
4. Plan remediation (re-run migration, manual fixes)

## Performance Tuning

### Batch Size Adjustment

**When to Adjust:**
- Batch processing time consistently > 5 minutes
- System resources underutilized (CPU < 50%)
- System resources overutilized (CPU > 80%)

**How to Adjust:**

Via JMX:
```
JMX Bean: FolderKeysMigrationConfig
Operation: setBatchSize([new_size])

Current: 10,000 records
Increase to: 15,000 (if resources allow)
Decrease to: 5,000 (if performance issues)
```

**Monitor After Adjustment:**
- Next 3 batches processing time
- System resource utilization
- Error rates

### Time Window Adjustment

**When to Extend:**
- Migration behind schedule
- Nightly throughput lower than expected
- Business approval obtained

**How to Adjust:**

Via JMX:
```
JMX Bean: FolderKeysMigrationConfig
Operation: setStartHour([hour])  # e.g., start earlier
Operation: setEndHour([hour])    # e.g., end later

Example: Extend from 8 hours to 10 hours
setStartHour(21)  # Start at 9 PM instead of 10 PM
```

**Considerations:**
- System maintenance windows
- Peak usage times
- DBA approval
- Impact on monitoring team

## Issue Escalation

### Level 1: Operations Team (Self-Resolution)
- Standard errors with known solutions
- Configuration adjustments
- Routine troubleshooting

### Level 2: On-Call Engineer (Within 30 minutes)
- Migration stalled
- High error rates
- System resource issues
- Unknown errors requiring investigation

### Level 3: Development Team (Within 4 hours)
- Application bugs
- Complex error patterns
- Code-level issues
- Design problems

### Level 4: DBA Team (Immediate for DB issues)
- Database connectivity failures
- Database performance problems
- Data corruption concerns
- Replication issues

### Level 5: Management (For decisions)
- Timeline adjustments needed
- Resource allocation decisions
- Risk escalations
- Scope changes

## Reporting

### Daily Status Email

**To:** Operations team, project manager
**When:** Daily at 10:00 AM
**Content:**
- Yesterday's progress summary
- Records migrated
- Error counts
- Current status (on track/delayed/issues)
- Any issues encountered
- Actions taken

**Template:**
```
Subject: FolderKeys Migration Daily Status - [Date]

Progress Summary:
- Total Records Migrated: [count] ([percentage]%)
- Records Migrated Last Night: [count]
- Failed Records: [count] ([error_rate]%)
- Current Status: [On Track/Delayed/Issues]

Database Progress:
- DB1: [percentage]% complete ([count] / [total])
- DB2: [percentage]% complete ([count] / [total])
- DB3: [percentage]% complete ([count] / [total])

Issues:
- [None / Description of issues]

Actions Taken:
- [None / Description of actions]

Estimated Completion: [date]
```

### Weekly Status Report

**To:** Stakeholders, management, project team
**When:** Monday mornings
**Content:**
- Week's progress summary
- Cumulative statistics
- Performance trends
- Issue summary
- Updated timeline
- Risks and mitigation

## Success Criteria

### Daily Success
- [ ] Migration executed during scheduled window
- [ ] Progress rate meets target (~2.4M records/night)
- [ ] Error rate < 1%
- [ ] No system performance issues
- [ ] Data consistency verified
- [ ] No critical issues

### Weekly Success
- [ ] On track for completion date
- [ ] No unresolved critical issues
- [ ] System health stable
- [ ] Error rates trending down or stable
- [ ] Stakeholders informed and confident

### Completion Criteria
- [ ] 100% of records migrated for all databases
- [ ] Final verification passed
- [ ] Error rate < 0.1% overall
- [ ] All discrepancies resolved
- [ ] Documentation updated
- [ ] Ready for Read Cutover phase

## Contacts

- **Operations Lead:** [Name, Phone, Email]
- **DBA Team:** [Name, Phone, Email]
- **Development Lead:** [Name, Phone, Email]
- **On-Call Engineer:** [Name, Phone, Email]
- **Project Manager:** [Name, Phone, Email]

## Document History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2025-10-10 | API Engineer | Initial version |
