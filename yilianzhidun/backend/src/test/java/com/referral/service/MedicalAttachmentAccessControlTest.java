package com.referral.service;

import com.referral.entity.*;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import com.referral.storage.EncryptedObjectStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicalAttachmentAccessControlTest {
 @Mock MedicalAttachmentMapper attachments; @Mock MedicalRecordMapper records; @Mock ReferralOrderMapper referrals;
 @Mock PatientMapper patients; @Mock UserMapper users; @Mock RecordAuthorizationMapper authorizations;
 @Mock OperationLogMapper logs; @Mock EncryptedObjectStorageService storage;

 private MedicalAttachmentService service(){return new MedicalAttachmentService(attachments,records,referrals,patients,users,authorizations,logs,storage);}

 @Test void patientCannotListAnotherPatientsRecordAttachments(){
  User actor=new User();actor.setId(7L);actor.setEnabled(1);when(users.selectById(7L)).thenReturn(actor);
  MedicalRecord record=new MedicalRecord();record.setId(20L);record.setPatientId(30L);when(records.selectById(20L)).thenReturn(record);
  Patient owner=new Patient();owner.setId(30L);owner.setUserId(8L);when(patients.selectById(30L)).thenReturn(owner);
  BusinessException error=assertThrows(BusinessException.class,()->service().list(7L,"PATIENT","MEDICAL_RECORD",20L));
  assertEquals(403,error.getCode());verifyNoInteractions(attachments,storage);
 }

 @Test void closedReferralRejectsNewMaterialEvenFromOwningPatient(){
  User actor=new User();actor.setId(7L);actor.setEnabled(1);when(users.selectById(7L)).thenReturn(actor);
  ReferralOrder order=new ReferralOrder();order.setId(40L);order.setPatientId(30L);order.setStatus("COMPLETED");when(referrals.selectById(40L)).thenReturn(order);
  Patient owner=new Patient();owner.setId(30L);owner.setUserId(7L);when(patients.selectById(30L)).thenReturn(owner);
  MultipartFile file=mock(MultipartFile.class);when(file.isEmpty()).thenReturn(false);when(file.getSize()).thenReturn(100L);when(file.getContentType()).thenReturn("application/pdf");
  BusinessException error=assertThrows(BusinessException.class,()->service().upload(7L,"PATIENT","REFERRAL_ORDER",40L,file));
  assertEquals(409,error.getCode());verifyNoInteractions(storage);
 }
}
