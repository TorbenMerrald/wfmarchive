package dk.bpas.wfmarchive.service;

public interface DocumentMigrationService {
    String NAME = "wfmarchive_DocumentMigrationService";


    def ExecAllTenants(String nRows, String isDemo)
    def Exec(String tenant, String database, String nRows, String isDemo)
    def ExecOnSpecifiedTables(String tenant, String database, String nRows, String isDemo, String table, String blobTable)
}