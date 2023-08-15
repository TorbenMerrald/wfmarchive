package dk.bpas.wfmarchive.jmx;

import dk.bpas.wfmarchive.core.AmazonS3ClientBean;
import dk.bpas.wfmarchive.service.AmazonS3Service;
import org.springframework.stereotype.Component;

import javax.inject.Inject;

@Component("wfmarchive_Amazon")
public class Amazon implements AmazonMBean {
    @Inject
    private AmazonS3Service amazonS3Service;
    @Inject
    private AmazonS3ClientBean amazonS3ClientBean;

    @Override
    public void refreshS3Client() {
        amazonS3Service.refreshS3Client();
    }

    @Override
    public String testConfiguredBucket() {
        return amazonS3ClientBean.s3ClientReference.get().listBuckets().toString();
    }
}