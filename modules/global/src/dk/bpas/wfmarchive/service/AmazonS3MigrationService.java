package dk.bpas.wfmarchive.service;

public interface AmazonS3MigrationService {
    public String Exec(final String tenant, final String databaseName, final String nDocs, final String nThreads, final String nDocsPerSecond);

    public static final String NAME = "wfmarchive_AmazonS3MigrationService";
}
