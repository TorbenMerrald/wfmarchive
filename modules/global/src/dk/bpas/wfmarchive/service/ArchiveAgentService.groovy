package dk.bpas.wfmarchive.service;

public interface ArchiveAgentService {
    String NAME = "wfmarchive_ArchiveAgentService";

    def RecalculateAllFolders(String fromDateYYYYMMDD, String toDateYYYYMMDD, String daysThresholdStr, String documentLimitStr, String threadPoolSizeStr)

    def RecalculateAllFolders(String tenant, String databaseName, String fromDateYYYYMMDD, String toDateYYYYMMDD, String daysThresholdStr, String documentLimitStr, String threadPoolSizeStr)

    def DeleteAllMarkedDocuments(String nOlderThanDays, String nMaxDeletesPerDatabase)

    def MarkDocumentsForDeletionFromDocumentType()

    def ExtractMetadataToInternalTable()

    def MarkDocumentsUsingInternalTable()

    def ExtractMetadataToDB2Table(String tenantId, String databaseName, String documentLimit)

    def MarkDocumentsUsingDB2Table(String tenantId, String databaseName)

    def MarkDocumentsUsingDB2Table(String tenantId, String databaseName, String maxDocuments)
}