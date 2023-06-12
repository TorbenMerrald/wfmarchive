package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.config.S3Config;
import org.springframework.stereotype.Service
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client

import javax.inject.Inject;

@Service(S3ClientService.NAME)
public class S3ClientServiceBean implements S3ClientService {

    @Inject
    S3Config s3Config

    @Override
    S3Client s3Client() {

        String accessKey = s3Config.getS3AccessKey()
        String secretKey = s3Config.getS3SecretAccessKey()
        String endpointUrl = s3Config.getS3EndpointUrl()
        String region = s3Config.getS3Region()

        // Create an S3 client
        return S3Client.builder()
                .endpointOverride(new URI(endpointUrl))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .region(Region.of(region))
                .build()

    }
}