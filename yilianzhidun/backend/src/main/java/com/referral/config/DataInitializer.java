package com.referral.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.*;
import com.referral.mapper.*;
import com.referral.util.SM2Util;
import com.referral.util.SM3Util;
import com.referral.util.SM4Util;
import com.referral.util.KeyEncryptionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.util.encoders.Hex;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.KeyPair;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "demo.data-enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PatientMapper patientMapper;
    private final HospitalMapper hospitalMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final com.referral.mapper.AppointmentMapper appointmentMapper;
    private final com.referral.mapper.InpatientOrderMapper inpatientOrderMapper;
    private final com.referral.mapper.NursingRecordMapper nursingRecordMapper;
    private final PasswordEncoder passwordEncoder;
    private final DemoCoreDataSeeder demoCoreDataSeeder;
    private final DemoPatientDataSeeder demoPatientDataSeeder;
    private final DemoNurseAuditSeeder demoNurseAuditSeeder;

    @Override
    public void run(String... args) {
        // 检查是否需要初始化：无数据 或 有占位符数据
        long userCount = userMapper.selectCount(new LambdaQueryWrapper<>());
        boolean hasPlaceholderData = patientMapper.selectCount(
            new LambdaQueryWrapper<Patient>().eq(Patient::getPublicKey, "PLACEHOLDER_PUBLIC_KEY")
        ) > 0;

        if (userCount > 0 && !hasPlaceholderData) {
            demoCoreDataSeeder.seed();
            log.info("核心数据已初始化");
            ensureExtraUsers();
            seedAuxiliaryData();
            ensurePatientIdCards();
            ensureOrganizationData();
            demoPatientDataSeeder.seed();
            demoNurseAuditSeeder.seed();
            return;
        }

        if (hasPlaceholderData) {
            demoCoreDataSeeder.seed();
            log.info(">>> 检测到占位符密钥，开始重新生成加密密钥...");
            regenerateKeys();
            log.info(">>> 密钥重生成完成!");
            ensureExtraUsers();
            seedAuxiliaryData();
            ensurePatientIdCards();
            ensureOrganizationData();
            demoPatientDataSeeder.seed();
            demoNurseAuditSeeder.seed();
            return;
        }

        log.info(">>> 开始初始化预设数据...");

        String pwd = passwordEncoder.encode("123456");

        User p1 = createUser("patient1", pwd, "张三", "PATIENT", "13800000001");
        User p2 = createUser("patient2", pwd, "李四", "PATIENT", "13800000002");
        User p3 = createUser("patient3", pwd, "王五", "PATIENT", "13800000003");

        User d1 = createUser("doctor1", pwd, "刘医生", "DOCTOR", "13900000001");
        User d2 = createUser("doctor2", pwd, "陈医生", "DOCTOR", "13900000002");
        createUser("supervisor1", pwd, "监管员赵", "SUPERVISOR", "13700000001");

        // 每个患者生成SM2密钥对 + 独立SM4密钥
        byte[] sm4Key1 = SM4Util.generateKey();
        byte[] sm4Key2 = SM4Util.generateKey();
        byte[] sm4Key3 = SM4Util.generateKey();

        KeyPair kp1 = SM2Util.generateKeyPair();
        KeyPair kp2 = SM2Util.generateKeyPair();
        KeyPair kp3 = SM2Util.generateKeyPair();

        createPatient(p1.getId(), kp1, "男", "1985-03-15", "510100198503150011");
        createPatient(p2.getId(), kp2, "女", "1990-07-20", "510100199007200022");
        createPatient(p3.getId(), kp3, "男", "1978-11-08", "510100197811080033");

        // 医生也需要SM2密钥对用于环签名(否则监管溯源无数据)
        createUserCrypto(d1.getId(), SM2Util.generateKeyPair());
        createUserCrypto(d2.getId(), SM2Util.generateKeyPair());

        Hospital h1 = createHospital("市中心人民医院", "三甲",
                "[\"心血管\",\"神经内科\",\"骨科\",\"肿瘤科\"]",
                30.5728, 104.0668, "市中心人民路100号", 45, 0.9530, 1200, 86);
        Hospital h2 = createHospital("市第二人民医院", "三乙",
                "[\"呼吸内科\",\"消化内科\",\"儿科\",\"急诊医学\"]",
                30.5828, 104.0768, "市南区建设路200号", 28, 0.9120, 800, 120);

        d1.setHospitalId(h1.getId());
        d1.setApprovalStatus("APPROVED");
        userMapper.updateById(d1);
        d2.setHospitalId(h2.getId());
        d2.setApprovalStatus("APPROVED");
        userMapper.updateById(d2);
        ensureOrganizationData();

        createRecord(p1.getId(), d1.getId(), sm4Key1, "OUTPATIENT",
                "患者张三因头晕、胸闷3天就诊。血压160/95mmHg。既往有高血压病史2年。诊断：原发性高血压2级。建议：转心血管专科进一步诊治。");
        createRecord(p2.getId(), d1.getId(), sm4Key2, "INPATIENT",
                "患者李四因血糖控制不佳入院。空腹血糖11.2mmol/L，糖化血红蛋白9.8%。诊断：2型糖尿病伴并发症。需转内分泌科住院治疗。");
        createRecord(p3.getId(), d2.getId(), sm4Key3, "OUTPATIENT",
                "患者王五因反复咳嗽、咳痰2周就诊。胸部CT示右上肺结节。建议：胸外科专科会诊。");
        createRecord(p1.getId(), d1.getId(), sm4Key1, "EMERGENCY",
                "患者张三突发胸痛3小时，伴大汗。ECG示ST段抬高。诊断：急性心肌梗死。需紧急转心血管介入中心。");
        createRecord(p2.getId(), d2.getId(), sm4Key2, "OUTPATIENT",
                "患者李四常规复诊，血压控制稳定，继续当前方案。");

        log.info(">>> 预设数据初始化完成: 6用户 + 2医院 + 5病历");

        demoCoreDataSeeder.seed();
        ensureExtraUsers();
        seedAuxiliaryData();
        ensurePatientIdCards();
        demoPatientDataSeeder.seed();
        demoNurseAuditSeeder.seed();
    }

    /**
     * 幂等地补充第二监管员(双人审批用)与护士账号(住院护理用)。
     */
    private void ensureExtraUsers() {
        String pwd = passwordEncoder.encode("123456");
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, "supervisor2")) == 0) {
            createUser("supervisor2", pwd, "监管员钱", "SUPERVISOR", "13700000002");
            log.info(">>> 已补充第二监管员 supervisor2 (双人交叉审批)");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, "supervisor3")) == 0) {
            createUser("supervisor3", pwd, "监管员孙", "SUPERVISOR", "13700000003");
            log.info(">>> 已补充第三监管员 supervisor3 (双人交叉审批)");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, "nurse1")) == 0) {
            createUser("nurse1", pwd, "孙护士", "NURSE", "13600000001");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, "nurse2")) == 0) {
            createUser("nurse2", pwd, "周护士", "NURSE", "13600000002");
        }
    }

    /**
     * 幂等地初始化预约叫号 / 住院医嘱 / 护理记录预置数据。
     */
    private void seedAuxiliaryData() {
        List<User> patientUsers = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, "PATIENT"));
        List<User> doctorUsers = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR"));
        List<User> nurseUsers = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, "NURSE"));
        if (patientUsers.isEmpty() || doctorUsers.isEmpty()) return;

        Long doctorId = doctorUsers.get(0).getId();
        Long nurseId = nurseUsers.isEmpty() ? null : nurseUsers.get(0).getId();

        // 预约叫号
        if (appointmentMapper.selectCount(new LambdaQueryWrapper<>()) == 0) {
            int q = 1;
            String[] slots = {"08:30", "09:00", "09:30"};
            String[] depts = {"心血管内科", "内分泌科", "呼吸内科"};
            for (int i = 0; i < patientUsers.size() && i < 3; i++) {
                Long pid = patientIdByUserId(patientUsers.get(i).getId());
                if (pid == null) continue;
                com.referral.entity.Appointment a = new com.referral.entity.Appointment();
                a.setPatientId(pid);
                a.setDoctorId(doctorId);
                a.setDept(depts[i % depts.length]);
                a.setAppointDate(LocalDate.now());
                a.setTimeSlot(slots[i % slots.length]);
                a.setQueueNo(q++);
                a.setStatus("WAITING");
                appointmentMapper.insert(a);
            }
            log.info(">>> 已初始化当日预约数据");
        }

        // 住院医嘱
        if (inpatientOrderMapper.selectCount(new LambdaQueryWrapper<>()) == 0 && patientUsers.size() >= 2) {
            Long pid = patientIdByUserId(patientUsers.get(1).getId());
            if (pid != null) {
                com.referral.entity.InpatientOrder o = new com.referral.entity.InpatientOrder();
                o.setPatientId(pid);
                o.setDoctorId(doctorId);
                o.setBedNo("A-08");
                o.setOrderContent("二级护理; 低盐低脂饮食; 监测血糖 qid; 门冬胰岛素 8U 三餐前皮下注射。");
                o.setOrderDate(LocalDate.now());
                o.setStatus("PENDING");
                inpatientOrderMapper.insert(o);
                log.info(">>> 已初始化住院医嘱数据");
            }
        }

        // 护理记录
        if (nursingRecordMapper.selectCount(new LambdaQueryWrapper<>()) == 0 && patientUsers.size() >= 2) {
            Long pid = patientIdByUserId(patientUsers.get(1).getId());
            if (pid != null) {
                com.referral.entity.NursingRecord n = new com.referral.entity.NursingRecord();
                n.setPatientId(pid);
                n.setNurseId(nurseId);
                n.setBedNo("A-08");
                n.setContent("患者神志清, 生命体征平稳。T 36.6℃, P 78次/分, BP 128/82mmHg。已协助完成餐前血糖监测。");
                n.setRecordTime(LocalDateTime.now());
                nursingRecordMapper.insert(n);
                log.info(">>> 已初始化护理记录数据");
            }
        }
    }

    private Long patientIdByUserId(Long userId) {
        Patient p = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
        return p != null ? p.getId() : null;
    }

    private User createUser(String username, String password, String realName, String role, String phone) {
        User u = new User();
        u.setUsername(username);
        u.setPassword(password);
        u.setRealName(realName);
        u.setRole(role);
        u.setApprovalStatus("APPROVED");
        u.setPhone(phone);
        u.setEnabled(1);
        userMapper.insert(u);
        return u;
    }

    private void ensureOrganizationData() {
        List<Hospital> hospitals = hospitalMapper.selectList(new LambdaQueryWrapper<Hospital>().orderByAsc(Hospital::getId));
        if (hospitals.isEmpty()) return;
        String pwd = passwordEncoder.encode("123456");
        User hospitalAdmin = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, "hospitaladmin1"));
        if (hospitalAdmin == null) hospitalAdmin = createUser("hospitaladmin1", pwd, "医院管理员", "HOSPITAL_ADMIN", "13500000001");
        hospitalAdmin.setHospitalId(hospitals.get(0).getId());
        hospitalAdmin.setApprovalStatus("APPROVED");
        userMapper.updateById(hospitalAdmin);

        User departmentAdmin = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, "departmentadmin1"));
        if (departmentAdmin == null) departmentAdmin = createUser("departmentadmin1", pwd, "科室管理员", "DEPARTMENT_ADMIN", "13500000002");
        departmentAdmin.setHospitalId(hospitals.get(0).getId());
        departmentAdmin.setApprovalStatus("APPROVED");
        userMapper.updateById(departmentAdmin);

        List<User> doctors = userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR").orderByAsc(User::getId));
        for (int i = 0; i < doctors.size(); i++) {
            User doctor = doctors.get(i);
            if (doctor.getHospitalId() == null) doctor.setHospitalId(hospitals.get(Math.min(i, hospitals.size() - 1)).getId());
            doctor.setApprovalStatus("APPROVED");
            userMapper.updateById(doctor);
        }
        List<User> nurses = userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getRole, "NURSE"));
        for (User nurse : nurses) {
            if (nurse.getHospitalId() == null) nurse.setHospitalId(hospitals.get(0).getId());
            nurse.setApprovalStatus("APPROVED");
            userMapper.updateById(nurse);
        }
    }

    private void createPatient(Long userId, KeyPair keyPair, String gender, String birthDate, String idCard) {
        Patient p = new Patient();
        p.setUserId(userId);
        p.setPublicKey(SM2Util.publicKeyToString(keyPair.getPublic()));
        // 加密私钥后存储
        String plainPrivateKey = SM2Util.privateKeyToString(keyPair.getPrivate());
        p.setPrivateKey(KeyEncryptionUtil.encryptKeyString(plainPrivateKey));
        p.setGender(gender);
        p.setBirthDate(LocalDate.parse(birthDate));
        p.setIdCard(idCard);
        patientMapper.insert(p);
    }

    /** 为已有患者补充演示用身份证号 */
    private void ensurePatientIdCards() {
        String[][] mapping = {
                {"patient1", "510100198503150011"},
                {"patient2", "510100199007200022"},
                {"patient3", "510100197811080033"}
        };
        for (String[] row : mapping) {
            User u = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, row[0]));
            if (u == null) continue;
            Patient p = patientMapper.selectOne(new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, u.getId()));
            if (p == null || (p.getIdCard() != null && !p.getIdCard().isEmpty())) continue;
            Patient update = new Patient();
            update.setId(p.getId());
            update.setIdCard(row[1]);
            patientMapper.updateById(update);
            log.info(">>> 已补充患者 {} 身份证号", row[0]);
        }
    }

    /**
     * 为非患者用户(医生)创建 SM2 密钥档案,供环签名/验签使用。
     * 复用 patient 表存储公私钥(全局按 user_id 查询)。
     */
    private void createUserCrypto(Long userId, KeyPair keyPair) {
        Patient p = new Patient();
        p.setUserId(userId);
        p.setPublicKey(SM2Util.publicKeyToString(keyPair.getPublic()));
        // 加密私钥后存储
        String plainPrivateKey = SM2Util.privateKeyToString(keyPair.getPrivate());
        p.setPrivateKey(KeyEncryptionUtil.encryptKeyString(plainPrivateKey));
        patientMapper.insert(p);
    }

    private Hospital createHospital(String name, String level, String specialties,
                                     double lat, double lng, String address,
                                     int waiting, double cureRate, int bedTotal, int bedAvail) {
        Hospital h = new Hospital();
        h.setName(name);
        h.setLevel(level);
        h.setSpecialties(specialties);
        h.setLatitude(lat);
        h.setLongitude(lng);
        h.setAddress(address);
        h.setWaitingCount(waiting);
        h.setCureRate(cureRate);
        h.setBedTotal(bedTotal);
        h.setBedAvailable(bedAvail);
        h.setPhone("028-8000000" + (hospitalMapper.selectCount(new LambdaQueryWrapper<>()) + 1));
        hospitalMapper.insert(h);
        return h;
    }

    private void createRecord(Long patientId, Long doctorId, byte[] sm4Key, String type, String content) {
        byte[] iv = SM4Util.generateIV();
        String encryptedContent = SM4Util.encrypt(content, sm4Key, iv);
        String sm3Hash = SM3Util.hash(content);

        MedicalRecord r = new MedicalRecord();
        r.setPatientId(patientId);
        r.setDoctorId(doctorId);
        r.setRecordType(type);
        r.setEncryptedContent(encryptedContent);
        r.setIv(Hex.toHexString(iv));
        r.setSm4Key(KeyEncryptionUtil.encryptKey(sm4Key));
        r.setSm3Hash(sm3Hash);
        r.setChainTxHash("0x" + SM3Util.hash(content + System.currentTimeMillis()).substring(0, 40));
        r.setStatus("ACTIVE");
        medicalRecordMapper.insert(r);
    }

    /**
     * 重新生成占位符数据的密钥（MySQL导入后调用）
     */
    private void regenerateKeys() {
        // 为所有患者生成SM2密钥对
        List<Patient> patients = patientMapper.selectList(
            new LambdaQueryWrapper<Patient>().eq(Patient::getPublicKey, "PLACEHOLDER_PUBLIC_KEY")
        );

        for (Patient p : patients) {
            KeyPair keyPair = SM2Util.generateKeyPair();
            Patient update = new Patient();
            update.setId(p.getId());
            update.setPublicKey(SM2Util.publicKeyToString(keyPair.getPublic()));
            update.setPrivateKey(KeyEncryptionUtil.encryptKeyString(SM2Util.privateKeyToString(keyPair.getPrivate())));
            patientMapper.updateById(update);
            log.info("患者 userId={} 密钥已重新生成", p.getUserId());
        }

        // 为医生也生成密钥对（环签名用）
        List<User> doctors = userMapper.selectList(
            new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR")
        );

        for (User doctor : doctors) {
            Long count = patientMapper.selectCount(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, doctor.getId())
            );
            if (count == 0) {
                createUserCrypto(doctor.getId(), SM2Util.generateKeyPair());
                log.info("医生 userId={} 密钥已生成", doctor.getId());
            }
        }

        // 生成病历数据的SM4密钥（如果有占位符）
        List<MedicalRecord> records = medicalRecordMapper.selectList(
            new LambdaQueryWrapper<MedicalRecord>().isNull(MedicalRecord::getSm4Key)
        );
        if (!records.isEmpty()) {
            byte[] sm4Key = SM4Util.generateKey();
            for (MedicalRecord r : records) {
                // 注意：无法恢复原始明文，这里只记录警告
                log.warn("病历 recordId={} 缺少SM4密钥，请重新上传病历数据", r.getId());
            }
        }
    }
}
