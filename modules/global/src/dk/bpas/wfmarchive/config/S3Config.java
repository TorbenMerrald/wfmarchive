package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.Default;
import com.haulmont.cuba.core.global.Secret;

@Source(type = SourceType.DATABASE)
public interface S3Config extends Config {

    @Property("s3.accesskey")
    @Default("")
    String getS3AccessKey();

    @Property("s3.secretaccesskey")
    @Secret
    @Default("")
    String getS3SecretAccessKey();

    @Property("s3.region")
    @Default("eu-west-1")
    String getS3Region();

    @Property("s3.chunksize")
    @Default("8MB")
    String getS3ChunkSize();

    @Property("s3.endpointurl")
    @Default("s3-eu-west-1.amazonaws.com")
    String getS3EndpointUrl();


}
