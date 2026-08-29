package com.referral.storage;

public interface ObjectStorageAdapter {
    void put(String objectKey, byte[] content, String contentType);
    byte[] get(String objectKey);
    void delete(String objectKey);
}
