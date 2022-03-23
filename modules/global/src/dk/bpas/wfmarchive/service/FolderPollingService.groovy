package dk.bpas.wfmarchive.service;

public interface FolderPollingService {
    String NAME = "wfmarchive_FolderPollingService";

    def ExecAllTenants()
    def Exec(String tenant, String database)
    def DeleteOldProcessedFilesAllTenants(Integer olderThanDays)
    def DeleteOldProcessedFiles(String tenant, String database, Integer olderThanDays)

}