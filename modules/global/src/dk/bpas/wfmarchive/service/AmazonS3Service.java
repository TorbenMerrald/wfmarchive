package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.global.FileStorageException;

import java.io.InputStream;

public interface AmazonS3Service {
    String NAME = "wfmarchive_AmazonS3Service";

    /**
     * Save an InputStream contents into file storage.
     *
     * @param inputStream file contents
     * @throws IllegalArgumentException if arguments are incorrect
     * @throws FileStorageException     if something goes wrong
     */
    void saveStream(String bucketName, String key, String contentType, InputStream inputStream) throws FileStorageException;

    /**
     * Save a byte array into file storage.
     *
     * @param key  file key*
     * @param data file contents
     * @throws IllegalArgumentException if arguments are incorrect
     * @throws FileStorageException     if something goes wrong
     */
    void saveFile(String bucketName, String key, String contentType, byte[] data) throws FileStorageException;

    void saveFile(String bucketName, String key, String contentType, InputStream dataStream, long contentLength) throws FileStorageException;

    /**
     * Remove a file from the file storage.
     *
     * @throws IllegalArgumentException if arguments are incorrect
     * @throws FileStorageException     if something goes wrong
     */
    void removeFile(String bucketName, String key) throws FileStorageException;

    /**
     * Return an input stream to load a file contents.
     *
     * @return input stream, must be closed after use
     * @throws IllegalArgumentException if arguments are incorrect
     * @throws FileStorageException     if something goes wrong
     */
    public InputStream openStream(String bucketName, String key) throws FileStorageException;

    /**
     * Load a file contents into byte array.
     *
     * @return file contents
     * @throws IllegalArgumentException if arguments are incorrect
     * @throws FileStorageException     if something goes wrong
     */
    byte[] loadFile(String bucketName, String key) throws FileStorageException;

    /**
     * Tests whether the file denoted by this file descriptor exists.
     *
     * @return true if the file denoted by this file descriptor exists
     * @throws IllegalArgumentException if arguments are incorrect
     */
    boolean fileExists(String bucketName, String key) throws FileStorageException;

    public String copyObject(String sourceBucketName, String sourceKey, String destinationBucketName, String destinationKey) throws FileStorageException;

    void refreshS3Client();
}