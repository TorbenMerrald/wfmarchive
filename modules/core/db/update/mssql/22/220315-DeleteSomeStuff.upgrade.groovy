import groovy.sql.Sql

log.info('Preparing cleanup before MultiTenancy changes')

/**
 * Bliver fyret af for sent, så denne metode kan ikke bruges til manuel opgradering af de 3 eksisterende kunder.
 *
 * https://doc.cuba-platform.com/manual-7.2/db_scripts_groovy.html
 */

//Sql sql = new Sql(ds)
//
// sql.execute """ drop table CUBASDBMT_TENANT; """

/*
sql.execute """ delete from SYS_DB_CHANGELOG where SCRIPT_NAME = '50-SDBMT/update/mssql/19/281019-migrationTenantId.sql'; """
sql.execute """ alter table SEC_USER DROP COLUMN TENANT_ID; """
sql.execute """ alter table SEC_USER DROP COLUMN DTYPE; """
*/

// Add post update action
/*
postUpdate.add({
    log.info('No POST update actions performed')
})*/
