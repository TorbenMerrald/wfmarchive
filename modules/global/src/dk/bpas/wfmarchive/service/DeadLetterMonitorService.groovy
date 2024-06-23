package dk.bpas.wfmarchive.service;

public interface DeadLetterMonitorService {
    String NAME = "wfmarchive_DeadLetterMonitorService";

    def informIfDeadLetter(String nYoungerThanDays)

    def retryDeadLetter()
}