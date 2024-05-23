package dk.bpas.wfmarchive.service;

public interface AmazonS3MigrationService {

    public String Exec(final String tenant, final String databaseName, final String nDocs, final String nThreads, final String nDocsPerSecond);

    public String ExecMoveFromS3ToMongoDb(final String tenant, final String databaseName, final String bucketPrefix, final String nDocs, final String nParallelUploadsLimit, final String nPermitsPerSecond) throws Exception;

    public String ExecCopyFromS3ToS3(final String tenant, final String databaseName, final String bucketPrefix, final String nDocs, final String nParallelUploadsLimit, final String nPermitsPerSecond) throws Exception;

    public static final String NAME = "wfmarchive_AmazonS3MigrationService";
}
