package com.referral.storage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StoredObjectReference {
    private String objectKey;
    private String encryptedDataKey;
    private String iv;
    private String sm3Hash;
    private long plainSize;
    private String contentType;
}
