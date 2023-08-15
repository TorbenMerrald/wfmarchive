package dk.bpas.wfmarchive.jmx;

import org.springframework.jmx.export.annotation.ManagedResource;
import com.haulmont.cuba.core.sys.jmx.JmxBean;

@JmxBean(module = "wfmarchive", alias = "amazon")
@ManagedResource(description = "JMX bean to refresh S3 connection")
public interface AmazonMBean {

    void refreshS3Client();

    String testConfiguredBucket();
}