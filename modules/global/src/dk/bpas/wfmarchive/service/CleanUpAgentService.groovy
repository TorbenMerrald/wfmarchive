package dk.bpas.wfmarchive.service;

public interface CleanUpAgentService {
    String NAME = "wfmarchive_CleanUpAgentService";

    def DeleteTempFiles(String nDaysOld)

    def DeleteLogFiles(String nDaysOld)

}