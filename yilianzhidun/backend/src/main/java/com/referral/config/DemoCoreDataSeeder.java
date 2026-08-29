package com.referral.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.Hospital;
import com.referral.entity.MedicalRecord;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.mapper.HospitalMapper;
import com.referral.mapper.MedicalRecordMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import com.referral.util.KeyEncryptionUtil;
import com.referral.util.SM2Util;
import com.referral.util.SM3Util;
import com.referral.util.SM4Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.util.encoders.Hex;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.KeyPair;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Idempotently repairs a partially initialized desktop demo database.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoCoreDataSeeder {
    private final UserMapper userMapper;
    private final PatientMapper patientMapper;
    private final HospitalMapper hospitalMapper;
    private final MedicalRecordMapper recordMapper;
    private final PasswordEncoder passwordEncoder;

    public void seed() {
        String password = passwordEncoder.encode("123456");
        User patient1 = ensureUser("patient1", password, "张三", "PATIENT", "13800000001");
        User patient2 = ensureUser("patient2", password, "李四", "PATIENT", "13800000002");
        User patient3 = ensureUser("patient3", password, "王五", "PATIENT", "13800000003");
        User doctor1 = ensureUser("doctor1", password, "刘医生", "DOCTOR", "13900000001");
        User doctor2 = ensureUser("doctor2", password, "陈医生", "DOCTOR", "13900000002");
        ensureUser("supervisor1", password, "监管员赵", "SUPERVISOR", "13700000001");

        Patient profile1 = ensurePatientProfile(
                patient1, "男", LocalDate.of(1985, 3, 15), "510100198503150011");
        Patient profile2 = ensurePatientProfile(
                patient2, "女", LocalDate.of(1990, 7, 20), "510100199007200022");
        Patient profile3 = ensurePatientProfile(
                patient3, "男", LocalDate.of(1978, 11, 8), "510100197811080033");
        ensureUserCrypto(doctor1);
        ensureUserCrypto(doctor2);

        List<Hospital> hospitals = ensureHospitals();
        Hospital hospital1 = hospitals.get(0);
        Hospital hospital2 = hospitals.size() > 1 ? hospitals.get(1) : hospital1;
        assignDoctor(doctor1, hospital1);
        assignDoctor(doctor2, hospital2);

        ensureRecords(profile1, doctor1, new String[]{
                "OUTPATIENT",
                "EMERGENCY",
                "EMERGENCY",
                "EMERGENCY",
                "INPATIENT"
        }, new String[]{
                "患者因头晕、胸闷就诊，既往有高血压病史，建议心血管专科进一步评估。",
                "患者突发胸痛伴大汗，心电图提示异常，疑似急性冠脉综合征，建议立即启动胸痛中心绿色通道并持续心电监护。",
                "患者突发言语含糊并伴右侧肢体无力约40分钟，疑似急性缺血性脑卒中，需在溶栓时间窗内转诊至卒中中心。",
                "患者交通伤后左下肢剧烈疼痛、活动受限，影像提示胫腓骨骨折，需转创伤中心评估手术并监测失血风险。",
                "患者因持续胸闷伴活动后气促入院观察，完善心肌酶、心脏超声及动态心电图检查后，建议继续心血管专科治疗并监测病情变化。"
        });
        ensureRecords(profile2, doctor1, new String[]{
                "INPATIENT",
                "OUTPATIENT",
                "EMERGENCY"
        }, new String[]{
                "患者因血糖控制不佳住院，建议内分泌专科规范治疗并定期复查。",
                "患者糖尿病复诊，近期血糖波动，建议调整治疗方案并加强饮食、运动及并发症筛查。",
                "患者高热、咳嗽伴进行性呼吸困难，血氧饱和度89%，疑似重症肺炎，需转至具备呼吸支持能力的医院。"
        });
        ensureRecords(profile3, doctor2, new String[]{
                "OUTPATIENT",
                "EMERGENCY",
                "EMERGENCY"
        }, new String[]{
                "患者反复咳嗽，胸部影像提示肺部结节，建议胸外科专科会诊。",
                "患者右下腹持续疼痛伴发热，查体提示麦氏点压痛，疑似急性阑尾炎，建议转普通外科急诊评估。",
                "患者突发呕血并伴头晕乏力，血压偏低，疑似上消化道出血，需紧急补液并转消化内镜中心。"
        });
        log.info("Demo core data is complete with 11 encrypted medical records");
    }

    private User ensureUser(String username, String password, String realName,
                            String role, String phone) {
        User existing = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (existing != null) {
            return existing;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setRealName(realName);
        user.setRole(role);
        user.setPhone(phone);
        user.setApprovalStatus("APPROVED");
        user.setEnabled(1);
        userMapper.insert(user);
        return user;
    }

    private Patient ensurePatientProfile(User user, String gender,
                                         LocalDate birthDate, String idCard) {
        Patient existing = findPatientByUserId(user.getId());
        if (existing != null) {
            return existing;
        }
        Patient patient = createCryptoProfile(user.getId());
        patient.setGender(gender);
        patient.setBirthDate(birthDate);
        patient.setIdCard(idCard);
        patient.setAddress("成都市");
        patientMapper.insert(patient);
        return patient;
    }

    private void ensureUserCrypto(User user) {
        if (findPatientByUserId(user.getId()) == null) {
            patientMapper.insert(createCryptoProfile(user.getId()));
        }
    }

    private Patient findPatientByUserId(Long userId) {
        return patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
    }

    private Patient createCryptoProfile(Long userId) {
        KeyPair keyPair = SM2Util.generateKeyPair();
        Patient patient = new Patient();
        patient.setUserId(userId);
        patient.setPublicKey(SM2Util.publicKeyToString(keyPair.getPublic()));
        patient.setPrivateKey(KeyEncryptionUtil.encryptKeyString(
                SM2Util.privateKeyToString(keyPair.getPrivate())));
        return patient;
    }

    private List<Hospital> ensureHospitals() {
        List<Hospital> approved = new ArrayList<>(hospitalMapper.selectList(
                new LambdaQueryWrapper<Hospital>()
                        .eq(Hospital::getStatus, "APPROVED")
                        .orderByAsc(Hospital::getId)));
        if (approved.isEmpty()) {
            approved.add(createHospital(
                    "市中心人民医院", "三级甲等",
                    "[\"心血管内科\",\"神经内科\",\"骨科\",\"肿瘤科\"]",
                    30.5728, 104.0668, "市中心人民路100号",
                    45, 0.9530, 1200, 86, "DEMO-HOSPITAL-001", "028-80000001"));
        }
        if (approved.size() < 2) {
            approved.add(createHospital(
                    "市第二人民医院", "三级乙等",
                    "[\"呼吸内科\",\"消化内科\",\"儿科\",\"急诊医学\"]",
                    30.5828, 104.0768, "市南区建设路200号",
                    28, 0.9120, 800, 120, "DEMO-HOSPITAL-002", "028-80000002"));
        }
        return approved;
    }

    private Hospital createHospital(String name, String level, String specialties,
                                    double latitude, double longitude, String address,
                                    int waitingCount, double cureRate, int bedTotal,
                                    int bedAvailable, String code, String phone) {
        Hospital hospital = new Hospital();
        hospital.setName(name);
        hospital.setLevel(level);
        hospital.setSpecialties(specialties);
        hospital.setLatitude(latitude);
        hospital.setLongitude(longitude);
        hospital.setAddress(address);
        hospital.setWaitingCount(waitingCount);
        hospital.setCureRate(cureRate);
        hospital.setBedTotal(bedTotal);
        hospital.setBedAvailable(bedAvailable);
        hospital.setCode(code);
        hospital.setPhone(phone);
        hospital.setStatus("APPROVED");
        hospitalMapper.insert(hospital);
        return hospital;
    }

    private void assignDoctor(User doctor, Hospital hospital) {
        boolean changed = false;
        if (doctor.getHospitalId() == null) {
            doctor.setHospitalId(hospital.getId());
            changed = true;
        }
        if (!"APPROVED".equals(doctor.getApprovalStatus())) {
            doctor.setApprovalStatus("APPROVED");
            changed = true;
        }
        if (changed) {
            userMapper.updateById(doctor);
        }
    }

    private void ensureRecords(Patient patient, User doctor,
                               String[] recordTypes, String[] contents) {
        if (recordTypes.length != contents.length) {
            throw new IllegalArgumentException("Demo record types and contents must have equal length");
        }
        long existingCount = recordMapper.selectCount(
                new LambdaQueryWrapper<MedicalRecord>()
                        .eq(MedicalRecord::getPatientId, patient.getId()));
        for (int index = (int) existingCount; index < contents.length; index++) {
            createRecord(patient.getId(), doctor.getId(), recordTypes[index], contents[index]);
        }
    }

    private void createRecord(Long patientId, Long doctorId,
                              String recordType, String content) {
        byte[] sm4Key = SM4Util.generateKey();
        byte[] iv = SM4Util.generateIV();
        MedicalRecord record = new MedicalRecord();
        record.setPatientId(patientId);
        record.setDoctorId(doctorId);
        record.setRecordType(recordType);
        record.setEncryptedContent(SM4Util.encrypt(content, sm4Key, iv));
        record.setIv(Hex.toHexString(iv));
        record.setSm4Key(KeyEncryptionUtil.encryptKey(sm4Key));
        record.setSm3Hash(SM3Util.hash(content));
        record.setChainTxHash("0x" + SM3Util.hash(
                "DEMO-RECORD:" + patientId + ":" + content).substring(0, 40));
        record.setStatus("ACTIVE");
        recordMapper.insert(record);
    }
}
