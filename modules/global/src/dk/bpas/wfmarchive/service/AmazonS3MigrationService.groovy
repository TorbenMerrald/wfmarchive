package dk.bpas.wfmarchive.service;

public interface AmazonS3MigrationService {
    String NAME = "wfmarchive_AmazonS3MigrationService";

    def Exec(String tenant, String database, String nDocs)

    //  def MigrateDocumentsToAmazonS3(String tenant, String databaseName)
}