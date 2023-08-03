package dk.bpas.wfmarchive.config;

import com.haulmont.cuba.core.config.Config;
import com.haulmont.cuba.core.config.Property;
import com.haulmont.cuba.core.config.Source;
import com.haulmont.cuba.core.config.SourceType;
import com.haulmont.cuba.core.config.defaults.DefaultInt;
import com.haulmont.cuba.core.config.defaults.DefaultString;
import com.haulmont.cuba.core.global.Secret;

@Source(type = SourceType.DATABASE)
public interface AmazonS3Config extends Config {

    @Property("s3.accesskey")
    String getS3AccessKey();

    @Property("s3.secretaccesskey")
    @Secret
    String getS3SecretAccessKey();

    @Property("s3.region")
    @DefaultString("eu-west-1")
    String getS3Region();

    @Property("s3.chunksize")
    @DefaultInt(8192)
    int getS3ChunkSize();

    @Property("s3.endpointurl")
    @DefaultString("s3-eu-west-1.amazonaws.com")
    String getS3EndpointUrl();

    @Property("s3.bucketname")
    @DefaultString("")
    String getS3Bucketname();


}
