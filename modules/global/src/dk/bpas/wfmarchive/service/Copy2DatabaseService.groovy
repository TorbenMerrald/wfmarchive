package dk.bpas.wfmarchive.service;

public interface Copy2DatabaseService {
    String NAME = "wfmarchive_Copy2DatabaseService";

    def CopyDatabase(String fromTenantId, String fromDatabaseName, String toTenantId, String toDatabaseName)

}