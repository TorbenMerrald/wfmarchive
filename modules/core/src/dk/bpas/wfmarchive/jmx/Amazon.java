package dk.bpas.wfmarchive.jmx;

import dk.bpas.wfmarchive.service.AmazonS3Service;
import org.springframework.stereotype.Component;

import javax.inject.Inject;

@Component("wfmarchive_Amazon")
public class Amazon implements AmazonMBean {
    @Inject
    private AmazonS3Service amazonS3Service;

    @Override
    public void refreshS3Client() {
        amazonS3Service.refreshS3Client();
    }
}