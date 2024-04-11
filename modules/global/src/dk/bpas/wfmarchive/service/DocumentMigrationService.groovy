package dk.bpas.wfmarchive.service;

public interface DocumentMigrationService {
    String NAME = "wfmarchive_DocumentMigrationService";


    def ExecAllTenants(String nRows, String isDemo)

    def Exec(String tenant, String database, String nRows, String isDemo)

    def ExecBySortDate(String tenant, String database, String nRows, String isDemo, String fromSortDate, String toSortDate)

    def ExecOnSpecifiedTables(String tenant, String database, String nRows, String isDemo, String table, String blobTable, String fromSortDate, String toSortDate)

    def ExecOnSpecifiedTables(String tenant, String database, String nRows, String isDemo, String table, String blobTable, String fromSortDate, String toSortDate, Boolean startOnProcess)

}