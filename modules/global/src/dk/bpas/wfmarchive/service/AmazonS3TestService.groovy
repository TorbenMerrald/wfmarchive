package dk.bpas.wfmarchive.service

public interface AmazonS3TestService {
    String NAME = "wfmarchive_AmazonS3TestService";

    def saveTestFile();
}