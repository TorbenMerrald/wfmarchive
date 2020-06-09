package dk.bpas.wfmarchive.service;

public interface DocumentMigrationService {
    String NAME = "wfmarchive_DocumentMigrationService";

    def Exec(String database, String isDemo)
}