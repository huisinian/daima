package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.*;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import com.referral.storage.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import java.util.*;

@Service @RequiredArgsConstructor
public class MedicalAttachmentService {
 private static final long MAX_SIZE=20L*1024*1024;
 private static final Set<String> TYPES=Set.of("application/pdf","image/jpeg","image/png","image/webp");
 private final MedicalAttachmentMapper attachments; private final MedicalRecordMapper records;
 private final ReferralOrderMapper referrals; private final PatientMapper patients; private final UserMapper users;
 private final RecordAuthorizationMapper authorizations; private final OperationLogMapper logs;
 private final EncryptedObjectStorageService storage;

 @Transactional public Map<String,Object> upload(Long actorId,String role,String ownerType,Long ownerId,MultipartFile file){
  String type=type(ownerType); validate(file); Long patientId=access(actorId,role,type,ownerId,true);
  StoredObjectReference stored;
  try{stored=storage.store(file.getBytes(),file.getContentType());}catch(Exception e){throw new BusinessException(500,"Attachment encryption or storage failed");}
  MedicalAttachment a=new MedicalAttachment(); a.setOwnerType(type);a.setOwnerId(ownerId);a.setPatientId(patientId);a.setUploaderId(actorId);
  a.setOriginalName(safeName(file.getOriginalFilename()));a.setContentType(stored.getContentType());a.setPlainSize(stored.getPlainSize());
  a.setObjectKey(stored.getObjectKey());a.setEncryptedDataKey(stored.getEncryptedDataKey());a.setIv(stored.getIv());a.setSm3Hash(stored.getSm3Hash());
  a.setStatus("ACTIVE");a.setCreateTime(LocalDateTime.now());
  try{attachments.insert(a);}catch(RuntimeException e){storage.delete(stored);throw e;}
  audit(actorId,"ATTACHMENT_UPLOAD",a.getId(),type+":"+ownerId);return metadata(a);
 }
 public List<Map<String,Object>> list(Long actorId,String role,String ownerType,Long ownerId){
  String type=type(ownerType);access(actorId,role,type,ownerId,false);List<Map<String,Object>> out=new ArrayList<>();
  attachments.selectList(new LambdaQueryWrapper<MedicalAttachment>().eq(MedicalAttachment::getOwnerType,type)
   .eq(MedicalAttachment::getOwnerId,ownerId).eq(MedicalAttachment::getStatus,"ACTIVE").orderByDesc(MedicalAttachment::getCreateTime))
   .forEach(a->out.add(metadata(a)));return out;
 }
 public Download download(Long actorId,String role,Long id){MedicalAttachment a=active(id);access(actorId,role,a.getOwnerType(),a.getOwnerId(),false);
  byte[] content=storage.read(ref(a));audit(actorId,"ATTACHMENT_DOWNLOAD",id,a.getOwnerType()+":"+a.getOwnerId());return new Download(a.getOriginalName(),a.getContentType(),content);}
 @Transactional public void delete(Long actorId,String role,Long id){MedicalAttachment a=active(id);access(actorId,role,a.getOwnerType(),a.getOwnerId(),true);
  if(!actorId.equals(a.getUploaderId())&&!"HOSPITAL_ADMIN".equals(role))throw new BusinessException(403,"Only uploader or scoped hospital administrator may delete");
  a.setStatus("DELETED");attachments.updateById(a);storage.delete(ref(a));audit(actorId,"ATTACHMENT_DELETE",id,a.getOwnerType()+":"+a.getOwnerId());}

 private Long access(Long actorId,String role,String type,Long ownerId,boolean write){
  User actor=users.selectById(actorId);if(actor==null||!Integer.valueOf(1).equals(actor.getEnabled()))throw new BusinessException(401,"User unavailable");
  if("MEDICAL_RECORD".equals(type)){MedicalRecord r=records.selectById(ownerId);if(r==null)throw new BusinessException(404,"Medical record not found");
   Patient p=patients.selectById(r.getPatientId());if(!write&&"SUPERVISOR".equals(role))return r.getPatientId();
   if("PATIENT".equals(role)&&p!=null&&actorId.equals(p.getUserId()))return r.getPatientId();
   if("DOCTOR".equals(role)&&doctorAccess(actor,r))return r.getPatientId();throw new BusinessException(403,"Medical record attachment is outside user scope");}
  ReferralOrder r=referrals.selectById(ownerId);if(r==null)throw new BusinessException(404,"Referral not found");Patient p=patients.selectById(r.getPatientId());
  boolean own="PATIENT".equals(role)&&p!=null&&actorId.equals(p.getUserId()),from="DOCTOR".equals(role)&&actorId.equals(r.getFromDoctorId());
  boolean target=actor.getHospitalId()!=null&&actor.getHospitalId().equals(r.getToHospitalId());
  if(write){if(!(own||from||("HOSPITAL_ADMIN".equals(role)&&target)))throw new BusinessException(403,"Referral attachment write is outside user scope");
   if(Set.of("COMPLETED","CANCELLED","TIMED_OUT").contains(r.getStatus()))throw new BusinessException(409,"Closed referral attachments cannot be changed");}
  else if(!(own||from||target||"SUPERVISOR".equals(role)))throw new BusinessException(403,"Referral attachment is outside user scope");return r.getPatientId();
 }
 private boolean doctorAccess(User d,MedicalRecord r){if(d.getId().equals(r.getDoctorId()))return true;if(!"APPROVED".equals(d.getApprovalStatus())||d.getHospitalId()==null)return false;
  return authorizations.selectCount(new LambdaQueryWrapper<RecordAuthorization>().eq(RecordAuthorization::getPatientId,r.getPatientId())
   .eq(RecordAuthorization::getHospitalId,d.getHospitalId()).eq(RecordAuthorization::getStatus,"ACTIVE")
   .and(q->q.isNull(RecordAuthorization::getRecordId).or().eq(RecordAuthorization::getRecordId,r.getId())))>0;}
 private void validate(MultipartFile f){if(f==null||f.isEmpty())throw new BusinessException(400,"Attachment is empty");if(f.getSize()>MAX_SIZE)throw new BusinessException(413,"Attachment exceeds 20 MB");if(!TYPES.contains(f.getContentType()))throw new BusinessException(415,"Only PDF, JPEG, PNG and WebP are allowed");}
 private String type(String s){String t=s==null?"":s.trim().toUpperCase(Locale.ROOT);if(!Set.of("MEDICAL_RECORD","REFERRAL_ORDER").contains(t))throw new BusinessException(400,"Unsupported attachment owner type");return t;}
 private MedicalAttachment active(Long id){MedicalAttachment a=attachments.selectById(id);if(a==null||!"ACTIVE".equals(a.getStatus()))throw new BusinessException(404,"Attachment not found");return a;}
 private StoredObjectReference ref(MedicalAttachment a){return new StoredObjectReference(a.getObjectKey(),a.getEncryptedDataKey(),a.getIv(),a.getSm3Hash(),a.getPlainSize(),a.getContentType());}
 private Map<String,Object> metadata(MedicalAttachment a){Map<String,Object> m=new LinkedHashMap<>();m.put("id",a.getId());m.put("ownerType",a.getOwnerType());m.put("ownerId",a.getOwnerId());m.put("originalName",a.getOriginalName());m.put("contentType",a.getContentType());m.put("size",a.getPlainSize());m.put("sm3Hash",a.getSm3Hash());m.put("uploaderId",a.getUploaderId());m.put("createTime",a.getCreateTime());return m;}
 private String safeName(String s){String n=s==null?"attachment":s.replace('\\','/');n=n.substring(n.lastIndexOf('/')+1).replaceAll("[\\r\\n\\t]","_");return n.length()>180?n.substring(n.length()-180):n;}
 private void audit(Long uid,String op,Long id,String detail){OperationLog l=new OperationLog();l.setUserId(uid);l.setOperationType(op);l.setTargetType("MEDICAL_ATTACHMENT");l.setTargetId(id);l.setDetail(detail);logs.insert(l);}
 public static final class Download{public final String fileName,contentType;public final byte[] content;public Download(String n,String t,byte[] c){fileName=n;contentType=t;content=c;}}
}
