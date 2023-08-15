package dk.bpas.wfmarchive.core;

import com.google.common.base.Strings;
import com.haulmont.cuba.core.sys.events.AppContextStartedEvent;
import dk.bpas.wfmarchive.config.AmazonS3Config;
import dk.bpas.wfmarchive.service.AmazonS3Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;

import javax.inject.Inject;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

@Component(AmazonS3ClientBean.NAME)
public class AmazonS3ClientBean {
    public static final String NAME = "wfmarchive_AmazonS3ClientBean";

    private static final Logger log = LoggerFactory.getLogger(AmazonS3Service.class);

    public AmazonS3Config getAmazonS3Config() {
        return amazonS3Config;
    }

    @Inject
    private AmazonS3Config amazonS3Config;

    public AtomicReference<S3Client> s3ClientReference = new AtomicReference<>();

    @EventListener
    public void initS3Client(AppContextStartedEvent event) {

        String createS3Client = System.getenv("CREATE_S3_CLIENT");

        if ("true".equalsIgnoreCase(createS3Client)) {
            log.info("Initializing S3 client");
            refreshS3Client();
        } else {
            log.info("S3 client creation is disabled as CREATE_S3_CLIENT is not set to true");
        }

    }

    protected AwsCredentialsProvider getAwsCredentialsProvider() {
        if (getAccessKey() != null && getSecretAccessKey() != null) {
            AwsCredentials awsCredentials = AwsBasicCredentials.create(getAccessKey(), getSecretAccessKey());
            return StaticCredentialsProvider.create(awsCredentials);
        } else {
            // Retrieves the credentials from environment variables - AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY
            return DefaultCredentialsProvider.builder().build();
        }

    }

    public void refreshS3Client() {
        AwsCredentialsProvider awsCredentialsProvider = getAwsCredentialsProvider();

        // Configure timeouts
        SdkHttpClient httpClient = UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(30)) // Connection timeout
                .build();

        try {
            if (Strings.isNullOrEmpty(amazonS3Config.getS3EndpointUrl())) {
                log.info("Refreshing S3 client without specifying endpoint URL");
                s3ClientReference.set(S3Client.builder()
                        .credentialsProvider(awsCredentialsProvider)
                        .region(Region.of(getRegionName()))
                        .httpClient(httpClient)  // Set the httpClient with timeout configurations
                        .build());
            } else {
                log.info("Refreshing S3 client with endpoint URL {}", amazonS3Config.getS3EndpointUrl());
                log.info(amazonS3Config.getS3Bucketname());

                s3ClientReference.set(S3Client.builder()
                        .credentialsProvider(awsCredentialsProvider)
                        .endpointOverride(URI.create(amazonS3Config.getS3EndpointUrl()))
                        .region(Region.of(getRegionName()))
                        .httpClient(httpClient)  // Set the httpClient with timeout configurations
                        .build());
            }
        } catch (RuntimeException e) {
            log.error(e.getMessage());
            // Additional error handling or logging if needed.
        }
    }

    protected String getRegionName() {
        return amazonS3Config.getS3Region();
    }

    protected String getSecretAccessKey() {
        return amazonS3Config.getS3SecretAccessKey();
    }

    protected String getAccessKey() {
        return amazonS3Config.getS3AccessKey();
    }

}