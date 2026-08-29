-- H2 数据库初始化
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    real_name VARCHAR(50) NOT NULL,
    role VARCHAR(20) NOT NULL,
    hospital_id BIGINT DEFAULT NULL,
    department_id BIGINT DEFAULT NULL,
    approval_status VARCHAR(20) DEFAULT 'APPROVED',
    phone VARCHAR(20) DEFAULT NULL,
    email VARCHAR(100) DEFAULT NULL,
    enabled TINYINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS patient (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    public_key CLOB NOT NULL,
    private_key CLOB NOT NULL,
    face_feature CLOB DEFAULT NULL,
    face_image_url VARCHAR(500) DEFAULT NULL,
    id_card VARCHAR(20) DEFAULT NULL,
    gender VARCHAR(4) DEFAULT NULL,
    birth_date DATE DEFAULT NULL,
    address VARCHAR(255) DEFAULT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS hospital (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    level VARCHAR(20) DEFAULT NULL,
    specialties VARCHAR(500) DEFAULT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    address VARCHAR(255) DEFAULT NULL,
    waiting_count INT DEFAULT 0,
    cure_rate DOUBLE DEFAULT 0,
    bed_total INT DEFAULT 0,
    bed_available INT DEFAULT 0,
    phone VARCHAR(20) DEFAULT NULL,
    code VARCHAR(50) DEFAULT NULL,
    status VARCHAR(20) DEFAULT 'APPROVED',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS medical_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT DEFAULT NULL,
    record_type VARCHAR(20) NOT NULL,
    encrypted_content CLOB NOT NULL,
    iv VARCHAR(64) NOT NULL,
    sm4_key VARCHAR(64) NOT NULL,
    sm3_hash VARCHAR(128) NOT NULL,
    chain_tx_hash VARCHAR(200) DEFAULT NULL,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patient(id)
);

CREATE TABLE IF NOT EXISTS referral_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL UNIQUE,
    from_doctor_id BIGINT NOT NULL,
    from_hospital_id BIGINT DEFAULT NULL,
    to_doctor_id BIGINT DEFAULT NULL,
    to_hospital_id BIGINT DEFAULT NULL,
    patient_id BIGINT NOT NULL,
    record_id BIGINT DEFAULT NULL,
    referral_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    reason CLOB DEFAULT NULL,
    diagnosis CLOB DEFAULT NULL,
    qr_code CLOB DEFAULT NULL,
    qr_used TINYINT DEFAULT 0,
    chain_tx_hash VARCHAR(200) DEFAULT NULL,
    gps_latitude DOUBLE DEFAULT NULL,
    gps_longitude DOUBLE DEFAULT NULL,
    emergency_category VARCHAR(50) DEFAULT NULL,
    recommend_hospitals CLOB DEFAULT NULL,
    submitted_at TIMESTAMP DEFAULT NULL,
    accepted_at TIMESTAMP DEFAULT NULL,
    completed_at TIMESTAMP DEFAULT NULL,
    deadline_at TIMESTAMP DEFAULT NULL,
    return_reason CLOB DEFAULT NULL,
    version BIGINT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES patient(id)
);

CREATE TABLE IF NOT EXISTS department (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hospital_id BIGINT NOT NULL,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(hospital_id, code),
    FOREIGN KEY (hospital_id) REFERENCES hospital(id)
);

CREATE TABLE IF NOT EXISTS referral_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    referral_id BIGINT NOT NULL,
    from_status VARCHAR(30) DEFAULT NULL,
    to_status VARCHAR(30) NOT NULL,
    action VARCHAR(30) NOT NULL,
    operator_id BIGINT NOT NULL,
    operator_role VARCHAR(30) NOT NULL,
    reason CLOB DEFAULT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (referral_id) REFERENCES referral_order(id)
);

CREATE INDEX IF NOT EXISTS idx_referral_target_status ON referral_order(to_hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_referral_patient ON referral_order(patient_id);
CREATE INDEX IF NOT EXISTS idx_referral_history_order ON referral_status_history(referral_id, create_time);

CREATE TABLE IF NOT EXISTS referral_reception (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    referral_id BIGINT NOT NULL UNIQUE,
    reception_type VARCHAR(20) NOT NULL,
    appointment_id BIGINT DEFAULT NULL,
    inpatient_order_id BIGINT DEFAULT NULL,
    confirmed_by BIGINT NOT NULL,
    status VARCHAR(20) DEFAULT 'CONFIRMED',
    confirmed_at TIMESTAMP NOT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (referral_id) REFERENCES referral_order(id)
);

ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS hospital_id BIGINT DEFAULT NULL;
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS department_id BIGINT DEFAULT NULL;
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS approval_status VARCHAR(20) DEFAULT 'APPROVED';
ALTER TABLE hospital ADD COLUMN IF NOT EXISTS code VARCHAR(50) DEFAULT NULL;
ALTER TABLE hospital ADD COLUMN IF NOT EXISTS status VARCHAR(20) DEFAULT 'APPROVED';
ALTER TABLE referral_order ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMP DEFAULT NULL;
ALTER TABLE referral_order ADD COLUMN IF NOT EXISTS accepted_at TIMESTAMP DEFAULT NULL;
ALTER TABLE referral_order ADD COLUMN IF NOT EXISTS completed_at TIMESTAMP DEFAULT NULL;
ALTER TABLE referral_order ADD COLUMN IF NOT EXISTS deadline_at TIMESTAMP DEFAULT NULL;
ALTER TABLE referral_order ADD COLUMN IF NOT EXISTS return_reason CLOB DEFAULT NULL;
ALTER TABLE referral_order ADD COLUMN IF NOT EXISTS version BIGINT DEFAULT 0;
UPDATE referral_order SET status = 'SUBMITTED', submitted_at = COALESCE(submitted_at, create_time)
WHERE status = 'PENDING';

CREATE TABLE IF NOT EXISTS operation_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    operation_type VARCHAR(50) NOT NULL,
    target_type VARCHAR(50) DEFAULT NULL,
    target_id BIGINT DEFAULT NULL,
    detail CLOB DEFAULT NULL,
    ring_signature CLOB DEFAULT NULL,
    linkable_tag VARCHAR(128) DEFAULT NULL,
    chain_tx_hash VARCHAR(200) DEFAULT NULL,
    ip_address VARCHAR(50) DEFAULT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

-- 兼容已存在的旧库: 补充 linkable_tag 列
ALTER TABLE operation_log ADD COLUMN IF NOT EXISTS linkable_tag VARCHAR(128) DEFAULT NULL;

-- 病历授权 (患者向医院开放/撤销病历访问权限, 上链存证)
CREATE TABLE IF NOT EXISTS record_authorization (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    hospital_id BIGINT NOT NULL,
    record_id BIGINT DEFAULT NULL,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    chain_tx_hash VARCHAR(200) DEFAULT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 门诊预约与叫号
CREATE TABLE IF NOT EXISTS appointment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    hospital_id BIGINT DEFAULT NULL,
    dept VARCHAR(50) DEFAULT NULL,
    appoint_date DATE DEFAULT NULL,
    time_slot VARCHAR(20) DEFAULT NULL,
    queue_no INT DEFAULT 0,
    status VARCHAR(20) DEFAULT 'WAITING',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 住院电子医嘱
CREATE TABLE IF NOT EXISTS inpatient_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    bed_no VARCHAR(20) DEFAULT NULL,
    order_content CLOB NOT NULL,
    order_date DATE DEFAULT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    executor_id BIGINT DEFAULT NULL,
    execute_time TIMESTAMP DEFAULT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 护士床位/日常护理记录
CREATE TABLE IF NOT EXISTS nursing_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    nurse_id BIGINT DEFAULT NULL,
    bed_no VARCHAR(20) DEFAULT NULL,
    content CLOB NOT NULL,
    temperature VARCHAR(20) DEFAULT NULL,
    blood_pressure VARCHAR(20) DEFAULT NULL,
    heart_rate VARCHAR(20) DEFAULT NULL,
    record_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 兼容已存在的旧库
ALTER TABLE inpatient_order ADD COLUMN IF NOT EXISTS executor_id BIGINT DEFAULT NULL;
ALTER TABLE inpatient_order ADD COLUMN IF NOT EXISTS execute_time TIMESTAMP DEFAULT NULL;
ALTER TABLE nursing_record ADD COLUMN IF NOT EXISTS temperature VARCHAR(20) DEFAULT NULL;
ALTER TABLE nursing_record ADD COLUMN IF NOT EXISTS blood_pressure VARCHAR(20) DEFAULT NULL;
ALTER TABLE nursing_record ADD COLUMN IF NOT EXISTS heart_rate VARCHAR(20) DEFAULT NULL;

-- TLRS 溯源双人审批 + 5小时临时凭证
CREATE TABLE IF NOT EXISTS trace_request (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    applicant_id BIGINT NOT NULL,
    target_record_id BIGINT NOT NULL,
    reason CLOB DEFAULT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    approver1_id BIGINT DEFAULT NULL,
    approver1_time TIMESTAMP DEFAULT NULL,
    approver2_id BIGINT DEFAULT NULL,
    approver2_time TIMESTAMP DEFAULT NULL,
    credential_token VARCHAR(128) DEFAULT NULL,
    credential_expire_time TIMESTAMP DEFAULT NULL,
    traced_doctor VARCHAR(100) DEFAULT NULL,
    traced_user_id BIGINT DEFAULT NULL,
    trace_used TINYINT DEFAULT 0,
    linkable_tag VARCHAR(128) DEFAULT NULL,
    chain_tx_hash VARCHAR(200) DEFAULT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS medical_attachment (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, owner_type VARCHAR(30) NOT NULL, owner_id BIGINT NOT NULL,
 patient_id BIGINT NOT NULL, uploader_id BIGINT NOT NULL, original_name VARCHAR(255) NOT NULL,
 content_type VARCHAR(100) NOT NULL, plain_size BIGINT NOT NULL, object_key VARCHAR(255) NOT NULL UNIQUE,
 encrypted_data_key VARCHAR(500) NOT NULL, iv VARCHAR(100) NOT NULL, sm3_hash VARCHAR(128) NOT NULL,
 status VARCHAR(20) DEFAULT 'ACTIVE', create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_attachment_owner ON medical_attachment(owner_type, owner_id, status);
