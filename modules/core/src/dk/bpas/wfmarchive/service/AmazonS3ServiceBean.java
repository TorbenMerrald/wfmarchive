package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.entity.FileDescriptor;
import com.haulmont.cuba.core.global.FileStorageException;
import dk.bpas.wfmarchive.config.AmazonS3Config;
import dk.bpas.wfmarchive.core.AmazonS3ClientBean;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import javax.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import static com.haulmont.bali.util.Preconditions.checkNotNullArgument;

@Service(AmazonS3Service.NAME)
public class AmazonS3ServiceBean implements AmazonS3Service {

    @Inject
    private AmazonS3Config amazonS3Config;
    @Inject
    private AmazonS3ClientBean amazonS3ClientBean;

    private static final Logger log = LoggerFactory.getLogger(AmazonS3Service.class);

    @Override
    public void saveStream(String bucketName, String key, String contentType, InputStream inputStream) throws FileStorageException {

        // checkNotNullArgument(fileDescr.getSize());

        try {
            saveFile(bucketName, key, contentType, IOUtils.toByteArray(inputStream));
        } catch (IOException e) {
            String message = String.format("Could not save file %s.", key);
            throw new FileStorageException(FileStorageException.Type.IO_EXCEPTION, message, e);
        }

    }


    @Override
    public void saveFile(String bucketName, String key, String contentType, byte[] data) throws FileStorageException {

        checkNotNullArgument(data, "File content is null");

        try {

            S3Client s3Client = amazonS3ClientBean.s3ClientReference.get();

            s3Client.putObject(PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(contentType)
                    .build(), RequestBody.fromBytes(data));

        } catch (S3Exception e) {
            String message = String.format("Could not save file %s. - %s", key, e.awsErrorDetails().errorMessage());
            throw new FileStorageException(FileStorageException.Type.IO_EXCEPTION, message);
        }
    }

    @Override
    public void saveFile(String bucketName, String key, String contentType, InputStream dataStream, long contentLength) throws FileStorageException {

        checkNotNullArgument(dataStream, "File content is null");

        try {

            // log.info("Trying to save file to S3: " + key + " - " + contentType + " - " + contentLength + " bytes");

            S3Client s3Client = amazonS3ClientBean.s3ClientReference.get();

            // log.info("Client has been returned");

            PutObjectResponse putObjectResponse = s3Client.putObject(PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(contentType)
                    .build(), RequestBody.fromInputStream(dataStream, contentLength));

            // log.info("File saved to S3 with response: " + putObjectResponse.toString());

        } catch (S3Exception e) {
            String message = String.format("Could not save file %s. - %s", key, e.awsErrorDetails().errorMessage());
            throw new FileStorageException(FileStorageException.Type.IO_EXCEPTION, message);
        } catch (Exception exception) {
            String message = String.format("Could not save file %s. - %s", key, exception.getMessage());
            throw new FileStorageException(FileStorageException.Type.IO_EXCEPTION, message);
        }
    }


    public void saveFileMultiPart(String key, String contentType, byte[] data) throws FileStorageException {

        checkNotNullArgument(data, "File content is null");

        try {
            S3Client s3Client = amazonS3ClientBean.s3ClientReference.get();

            int chunkSize = 5 * 1024 * 1024; // 5MB, the minimum chunk size allowed by S3

            String bucketName = amazonS3Config.getS3Bucketname();

            if (data.length <= chunkSize) {
                s3Client.putObject(PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .contentType(contentType)
                        .build(), RequestBody.fromBytes(data));
                return;
            }

            CreateMultipartUploadRequest createMultipartUploadRequest = CreateMultipartUploadRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(contentType)
                    .build();
            CreateMultipartUploadResponse response = s3Client.createMultipartUpload(createMultipartUploadRequest);

            List<CompletedPart> completedParts = new ArrayList<>();
            for (int i = 0; i * chunkSize < data.length; i++) {
                int partNumber = i + 1;
                UploadPartRequest uploadPartRequest = UploadPartRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .uploadId(response.uploadId())
                        .partNumber(partNumber)
                        .build();
                int endChunkPosition = Math.min(partNumber * chunkSize, data.length);
                byte[] chunkBytes = getChunkBytes(data, i * chunkSize, endChunkPosition);
                String eTag = s3Client.uploadPart(uploadPartRequest, RequestBody.fromBytes(chunkBytes)).eTag();
                CompletedPart part = CompletedPart.builder()
                        .partNumber(partNumber)
                        .eTag(eTag)
                        .build();
                completedParts.add(part);
            }

            CompletedMultipartUpload completedMultipartUpload = CompletedMultipartUpload.builder().parts(completedParts).build();
            CompleteMultipartUploadRequest completeMultipartUploadRequest =
                    CompleteMultipartUploadRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .uploadId(response.uploadId())
                            .multipartUpload(completedMultipartUpload).build();
            s3Client.completeMultipartUpload(completeMultipartUploadRequest);
        } catch (S3Exception e) {
            String message = String.format("Could not save file %s. - %s", key, e.awsErrorDetails().errorMessage());
            throw new FileStorageException(FileStorageException.Type.IO_EXCEPTION, message);
        }
    }


    protected byte[] getChunkBytes(byte[] data, int start, int end) {
        byte[] chunkBytes = new byte[end - start];
        System.arraycopy(data, start, chunkBytes, 0, end - start);
        return chunkBytes;
    }

    @Override
    public void removeFile(String bucketName, String key) throws FileStorageException {
        try {
            S3Client s3Client = amazonS3ClientBean.s3ClientReference.get();
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            s3Client.deleteObject(deleteObjectRequest);
        } catch (S3Exception e) {
            String message = String.format("Could not delete file %s. - %s", key, e.awsErrorDetails().errorMessage());
            throw new FileStorageException(FileStorageException.Type.IO_EXCEPTION, message);
        }
    }

    @Override
    public InputStream openStream(String bucketName, String key) throws FileStorageException {
        InputStream is;
        try {
            S3Client s3Client = amazonS3ClientBean.s3ClientReference.get();
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            is = s3Client.getObject(getObjectRequest, ResponseTransformer.toInputStream());
        } catch (S3Exception e) {
            String message = String.format("Could not load file %s. - %s", key, e.awsErrorDetails().errorMessage());
            throw new FileStorageException(FileStorageException.Type.IO_EXCEPTION, message);
        }
        return is;
    }

    @Override
    public byte[] loadFile(String bucketName, String key) throws FileStorageException {
        try (InputStream inputStream = openStream(bucketName, key)) {
            return IOUtils.toByteArray(inputStream);
        } catch (IOException e) {
            throw new FileStorageException(FileStorageException.Type.IO_EXCEPTION, key, e);
        }
    }

    @Override
    public boolean fileExists(String bucketName, String key) {
        S3Client s3Client = amazonS3ClientBean.s3ClientReference.get();
        ListObjectsV2Request listObjectsReqManual = ListObjectsV2Request.builder()
                .bucket(bucketName)
                .prefix(key)
                .maxKeys(1)
                .build();
        ListObjectsV2Response listObjResponse = s3Client.listObjectsV2(listObjectsReqManual);
        return listObjResponse.contents().stream()
                .map(S3Object::key)
                .collect(Collectors.toList())
                .contains(key);
    }

    @Override
    public String copyObject(String sourceBucketName, String sourceKey, String destinationBucketName, String destinationKey) throws FileStorageException {

        S3Client s3Client = amazonS3ClientBean.s3ClientReference.get();

        CopyObjectRequest copyReq = CopyObjectRequest.builder()
                .sourceBucket(sourceBucketName)
                .sourceKey(sourceKey)
                .destinationBucket(destinationBucketName)
                .destinationKey(destinationKey)
                .build();

        CopyObjectResponse copyRes = s3Client.copyObject(copyReq);

        return copyRes.copyObjectResult().toString();

    }


    @Override
    public void refreshS3Client() {
        amazonS3ClientBean.refreshS3Client();
    }

    protected String resolveFileName(String tenantId, String databaseName, ObjectId objectId, String fileName) {
        String key = tenantId + "/" + databaseName + "/" + objectId.toString() + fileName;
        return key;
    }

    /**
     * INTERNAL. Don't use in application code.
     */
    protected String getStorageDir(Date createDate) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(createDate);
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;
        int day = cal.get(Calendar.DAY_OF_MONTH);

        return String.format("%d/%s", year,
                StringUtils.leftPad(String.valueOf(month), 2, '0'));
    }

    protected String getFileName(FileDescriptor fileDescriptor) {
        if (StringUtils.isNotBlank(fileDescriptor.getExtension())) {
            return fileDescriptor.getId().toString() + "." + fileDescriptor.getExtension();
        } else {
            return fileDescriptor.getId().toString();
        }
    }


}