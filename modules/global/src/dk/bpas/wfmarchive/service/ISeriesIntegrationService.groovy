package dk.bpas.wfmarchive.service;

public interface ISeriesIntegrationService {
    String NAME = "wfmarchive_ISeriesIntegrationService";

    def ExecAllTenants()

    def Exec(String tenant, String database)

    def ExecOnSpecifiedTables(String tenant, String database, String table)

}