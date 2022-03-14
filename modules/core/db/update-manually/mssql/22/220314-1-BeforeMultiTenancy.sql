-- Deleting info in existing wfmarchive databases, so that they can be upgraded to MultiTenancy
drop table CUBASDBMT_TENANT;
delete from SYS_DB_CHANGELOG where SCRIPT_NAME = '50-SDBMT/update/mssql/19/281019-migrationTenantId.sql';