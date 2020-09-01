package dk.bpas.wfmarchive.service;

public interface FolderPollingService {
    String NAME = "wfmarchive_FolderPollingService";

    def Exec()
    def DeleteOldProcessedFiles(Integer olderThanDays)
}