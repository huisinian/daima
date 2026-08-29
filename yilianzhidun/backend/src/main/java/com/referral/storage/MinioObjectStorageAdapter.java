package com.referral.storage;

import io.minio.*;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;

@Component
@ConditionalOnProperty(name = "storage.provider", havingValue = "minio")
public class MinioObjectStorageAdapter implements ObjectStorageAdapter {
    private final MinioClient client;
    private final String bucket;

    @SneakyThrows
    public MinioObjectStorageAdapter(@Value("${storage.endpoint}") String endpoint,
                                     @Value("${storage.access-key}") String accessKey,
                                     @Value("${storage.secret-key}") String secretKey,
                                     @Value("${storage.bucket}") String bucket) {
        if (endpoint.isBlank() || accessKey.isBlank() || secretKey.isBlank() || bucket.isBlank()) {
            throw new IllegalStateException("MinIO production configuration is incomplete");
        }
        this.client = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.bucket = bucket;
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

    @Override
    @SneakyThrows
    public void put(String objectKey, byte[] content, String contentType) {
        client.putObject(PutObjectArgs.builder().bucket(bucket).object(objectKey)
                .stream(new ByteArrayInputStream(content), content.length, -1)
                .contentType(contentType).build());
    }

    @Override
    @SneakyThrows
    public byte[] get(String objectKey) {
        try (java.io.InputStream stream = client.getObject(
                GetObjectArgs.builder().bucket(bucket).object(objectKey).build())) {
            return stream.readAllBytes();
        }
    }

    @Override
    @SneakyThrows
    public void delete(String objectKey) {
        client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
    }
}
