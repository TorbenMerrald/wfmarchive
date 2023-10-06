package dk.bpas.wfmarchive.service;

public interface ArchiveAgentService {
    String NAME = "wfmarchive_ArchiveAgentService";

    def RecalculateAllFolders(String tenant, String databaseName)

    def DeleteAllMarkedDocuments(String nOlderThanDays, String nMaxDeletesPerDatabase)

    def MarkDocumentsForDeletionFromDocumentType()

    def MarkDocumentsForDeletionUsingInternalTable()
}