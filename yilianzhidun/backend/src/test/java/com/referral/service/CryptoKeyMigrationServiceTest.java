package com.referral.service;

import com.referral.entity.MedicalRecord;
import com.referral.entity.MedicalAttachment;
import com.referral.entity.OperationLog;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.mapper.MedicalRecordMapper;
import com.referral.mapper.MedicalAttachmentMapper;
import com.referral.mapper.OperationLogMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import com.referral.util.KeyEncryptionUtil;
import com.referral.util.KeyEnvelopeCodec;
import com.referral.util.RingSignatureUtil;
import com.referral.util.SM2Util;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CryptoKeyMigrationServiceTest {

    @Test
    void rewrapsLegacyProfileKeysAndBackfillsMissingUploadSignatureWithoutChangingRecordContent() {
        PatientMapper patients = mock(PatientMapper.class);
        MedicalRecordMapper records = mock(MedicalRecordMapper.class);
        MedicalAttachmentMapper attachments = mock(MedicalAttachmentMapper.class);
        OperationLogMapper logs = mock(OperationLogMapper.class);
        UserMapper users = mock(UserMapper.class);

        KeyPair pair = SM2Util.generateKeyPair();
        String publicKey = SM2Util.publicKeyToString(pair.getPublic());
        String privateKey = SM2Util.privateKeyToString(pair.getPrivate());
        String legacyPrivate = KeyEnvelopeCodec.encrypt(privateKey.getBytes(StandardCharsets.UTF_8),
                System.getenv("MEDICAL_LEGACY_MASTER_KEY"));

        Patient doctorProfile = new Patient();
        doctorProfile.setId(7L);
        doctorProfile.setUserId(2L);
        doctorProfile.setPublicKey(publicKey);
        doctorProfile.setPrivateKey(legacyPrivate);

        User doctor = new User();
        doctor.setId(2L);
        doctor.setRole("DOCTOR");

        MedicalRecord record = new MedicalRecord();
        record.setId(25L);
        record.setDoctorId(2L);
        record.setSm3Hash("record-hash");
        record.setEncryptedContent("must-not-change");
        String currentSm4Key = KeyEncryptionUtil.encryptKey("0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        record.setSm4Key(currentSm4Key);

        MedicalAttachment attachment = new MedicalAttachment();
        attachment.setId(9L);
        attachment.setObjectKey("records/25/report.pdf.enc");
        String legacyAttachmentKey = KeyEnvelopeCodec.encrypt(
                "attachment-key-16".getBytes(StandardCharsets.UTF_8),
                System.getenv("MEDICAL_LEGACY_MASTER_KEY"));
        attachment.setEncryptedDataKey(legacyAttachmentKey);

        OperationLog upload = new OperationLog();
        upload.setId(31L);
        upload.setUserId(2L);
        upload.setOperationType("UPLOAD_RECORD");
        upload.setTargetType("MEDICAL_RECORD");
        upload.setTargetId(25L);

        when(patients.selectList(null)).thenReturn(List.of(doctorProfile));
        when(records.selectList(null)).thenReturn(List.of(record));
        when(attachments.selectList(null)).thenReturn(List.of(attachment));
        when(users.selectList(any())).thenReturn(List.of(doctor));
        when(logs.selectList(null)).thenReturn(List.of(upload));

        CryptoKeyMigrationService service = new CryptoKeyMigrationService(patients, records, attachments, logs, users);
        CryptoKeyMigrationService.MigrationReport report = service.migrate();

        assertEquals(1, report.getRewrappedProfiles());
        assertEquals(0, report.getRewrappedRecordKeys());
        assertEquals(1, report.getRewrappedAttachmentKeys());
        assertEquals(1, report.getBackfilledSignatures());
        assertEquals(privateKey, KeyEncryptionUtil.decryptKeyString(doctorProfile.getPrivateKey()));
        assertNotEquals(legacyPrivate, doctorProfile.getPrivateKey());
        assertEquals(currentSm4Key, record.getSm4Key());
        assertEquals("must-not-change", record.getEncryptedContent());
        assertNotEquals(legacyAttachmentKey, attachment.getEncryptedDataKey());
        assertArrayEquals("attachment-key-16".getBytes(StandardCharsets.UTF_8),
                KeyEncryptionUtil.decryptKey(attachment.getEncryptedDataKey()));
        verify(attachments).updateById(attachment);

        ArgumentCaptor<OperationLog> updated = ArgumentCaptor.forClass(OperationLog.class);
        verify(logs).updateById(updated.capture());
        assertNotNull(updated.getValue().getRingSignature());
        assertNotNull(updated.getValue().getLinkableTag());
        assertTrue(RingSignatureUtil.tlrVerify(updated.getValue().getRingSignature()));
    }
}
