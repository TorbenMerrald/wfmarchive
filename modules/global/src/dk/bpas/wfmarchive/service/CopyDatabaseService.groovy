package dk.bpas.wfmarchive.service


public interface CopyDatabaseService {
    String NAME = "wfmarchive_CopyDatabaseService";

    def CopyDatabase(String fromTenantId, String fromDatabaseName, String toTenantId, String toDatabaseName)


}