package dk.bpas.wfmarchive.service

import software.amazon.awssdk.services.s3.S3Client;


public interface S3ClientService {
    String NAME = "wfmarchive_S3ClientService";

    S3Client s3Client();
}