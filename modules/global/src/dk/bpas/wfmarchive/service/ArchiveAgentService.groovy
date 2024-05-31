package dk.bpas.wfmarchive.service;

public interface ArchiveAgentService {
    String NAME = "wfmarchive_ArchiveAgentService";

    def RecalculateAllFolders(String nDaysSince, String nDocuments)

    def RecalculateAllFolders(String tenant, String databaseName, String nDaysSince, String nDocuments)

    def DeleteAllMarkedDocuments(String nOlderThanDays, String nMaxDeletesPerDatabase)

    def MarkDocumentsForDeletionFromDocumentType()

    def ExtractMetadataToInternalTable()

    def MarkDocumentsUsingInternalTable()

    def ExtractMetadataToDB2Table(String tenantId, String databaseName)

    def MarkDocumentsUsingDB2Table(String tenantId, String databaseName)
}