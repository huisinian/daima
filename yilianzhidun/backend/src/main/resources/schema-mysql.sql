CREATE TABLE IF NOT EXISTS sys_user (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) NOT NULL UNIQUE,
 password VARCHAR(255) NOT NULL, real_name VARCHAR(50) NOT NULL, role VARCHAR(30) NOT NULL,
 hospital_id BIGINT, department_id BIGINT, approval_status VARCHAR(20) DEFAULT 'APPROVED',
 phone VARCHAR(20), email VARCHAR(100), enabled TINYINT DEFAULT 1,
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_user_role(role), INDEX idx_user_hospital(hospital_id));

CREATE TABLE IF NOT EXISTS patient (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL UNIQUE,
 public_key TEXT NOT NULL, private_key TEXT NOT NULL, face_feature TEXT, face_image_url VARCHAR(500),
 id_card VARCHAR(20), gender VARCHAR(4), birth_date DATE, address VARCHAR(255),
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 CONSTRAINT fk_patient_user FOREIGN KEY (user_id) REFERENCES sys_user(id));

CREATE TABLE IF NOT EXISTS hospital (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100) NOT NULL, level VARCHAR(20), specialties VARCHAR(500),
 latitude DOUBLE NOT NULL, longitude DOUBLE NOT NULL, address VARCHAR(255), waiting_count INT DEFAULT 0,
 cure_rate DOUBLE DEFAULT 0, bed_total INT DEFAULT 0, bed_available INT DEFAULT 0, phone VARCHAR(20),
 code VARCHAR(50), status VARCHAR(20) DEFAULT 'PENDING', create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, UNIQUE KEY uk_hospital_code(code));

CREATE TABLE IF NOT EXISTS department (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, hospital_id BIGINT NOT NULL, code VARCHAR(50) NOT NULL,
 name VARCHAR(100) NOT NULL, status VARCHAR(20) DEFAULT 'PENDING', create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_department_code(hospital_id, code), CONSTRAINT fk_department_hospital FOREIGN KEY (hospital_id) REFERENCES hospital(id));

CREATE TABLE IF NOT EXISTS medical_record (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, patient_id BIGINT NOT NULL, doctor_id BIGINT, record_type VARCHAR(20) NOT NULL,
 encrypted_content LONGTEXT NOT NULL, iv VARCHAR(64) NOT NULL, sm4_key VARCHAR(512) NOT NULL,
 sm3_hash VARCHAR(128) NOT NULL, chain_tx_hash VARCHAR(200), status VARCHAR(20) DEFAULT 'ACTIVE',
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_record_patient(patient_id), CONSTRAINT fk_record_patient FOREIGN KEY (patient_id) REFERENCES patient(id));

CREATE TABLE IF NOT EXISTS referral_order (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, order_no VARCHAR(64) NOT NULL UNIQUE, from_doctor_id BIGINT NOT NULL,
 from_hospital_id BIGINT, to_doctor_id BIGINT, to_hospital_id BIGINT, patient_id BIGINT NOT NULL, record_id BIGINT,
 referral_type VARCHAR(20) NOT NULL, status VARCHAR(30) DEFAULT 'SUBMITTED', reason LONGTEXT, diagnosis LONGTEXT,
 qr_code LONGTEXT, qr_used TINYINT DEFAULT 0, chain_tx_hash VARCHAR(200), gps_latitude DOUBLE, gps_longitude DOUBLE,
 emergency_category VARCHAR(50), recommend_hospitals LONGTEXT, submitted_at DATETIME, accepted_at DATETIME,
 completed_at DATETIME, deadline_at DATETIME, return_reason LONGTEXT, version BIGINT DEFAULT 0,
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_referral_target_status(to_hospital_id,status), INDEX idx_referral_patient(patient_id),
 CONSTRAINT fk_referral_patient FOREIGN KEY (patient_id) REFERENCES patient(id));

CREATE TABLE IF NOT EXISTS referral_status_history (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, referral_id BIGINT NOT NULL, from_status VARCHAR(30), to_status VARCHAR(30) NOT NULL,
 action VARCHAR(30) NOT NULL, operator_id BIGINT NOT NULL, operator_role VARCHAR(30) NOT NULL, reason LONGTEXT,
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, INDEX idx_history_referral_time(referral_id,create_time),
 CONSTRAINT fk_history_referral FOREIGN KEY (referral_id) REFERENCES referral_order(id));

CREATE TABLE IF NOT EXISTS referral_reception (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, referral_id BIGINT NOT NULL UNIQUE, reception_type VARCHAR(20) NOT NULL,
 appointment_id BIGINT, inpatient_order_id BIGINT, confirmed_by BIGINT NOT NULL, status VARCHAR(20) DEFAULT 'CONFIRMED',
 confirmed_at DATETIME NOT NULL, create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT fk_reception_referral FOREIGN KEY (referral_id) REFERENCES referral_order(id));

CREATE TABLE IF NOT EXISTS operation_log (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, operation_type VARCHAR(50) NOT NULL,
 target_type VARCHAR(50), target_id BIGINT, detail LONGTEXT, ring_signature LONGTEXT, linkable_tag VARCHAR(128),
 chain_tx_hash VARCHAR(200), ip_address VARCHAR(50), create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_operation_user_time(user_id,create_time), CONSTRAINT fk_operation_user FOREIGN KEY (user_id) REFERENCES sys_user(id));

CREATE TABLE IF NOT EXISTS record_authorization (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, patient_id BIGINT NOT NULL, hospital_id BIGINT NOT NULL, record_id BIGINT,
 status VARCHAR(20) DEFAULT 'ACTIVE', chain_tx_hash VARCHAR(200), create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 CONSTRAINT fk_authorization_patient FOREIGN KEY (patient_id) REFERENCES patient(id),
 CONSTRAINT fk_authorization_hospital FOREIGN KEY (hospital_id) REFERENCES hospital(id));

CREATE TABLE IF NOT EXISTS appointment (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, patient_id BIGINT NOT NULL, doctor_id BIGINT NOT NULL, hospital_id BIGINT,
 dept VARCHAR(50), appoint_date DATE, time_slot VARCHAR(20), queue_no INT DEFAULT 0, status VARCHAR(20) DEFAULT 'WAITING',
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 CONSTRAINT fk_appointment_patient FOREIGN KEY (patient_id) REFERENCES patient(id));

CREATE TABLE IF NOT EXISTS inpatient_order (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, patient_id BIGINT NOT NULL, doctor_id BIGINT NOT NULL, bed_no VARCHAR(20),
 order_content LONGTEXT NOT NULL, order_date DATE, status VARCHAR(20) DEFAULT 'PENDING', executor_id BIGINT, execute_time DATETIME,
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, CONSTRAINT fk_inpatient_patient FOREIGN KEY (patient_id) REFERENCES patient(id));

CREATE TABLE IF NOT EXISTS nursing_record (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, patient_id BIGINT NOT NULL, nurse_id BIGINT, bed_no VARCHAR(20), content LONGTEXT NOT NULL,
 temperature VARCHAR(20), blood_pressure VARCHAR(20), heart_rate VARCHAR(20), record_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, CONSTRAINT fk_nursing_patient FOREIGN KEY (patient_id) REFERENCES patient(id));

CREATE TABLE IF NOT EXISTS trace_request (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, applicant_id BIGINT NOT NULL, target_record_id BIGINT NOT NULL, reason LONGTEXT,
 status VARCHAR(20) DEFAULT 'PENDING', approver1_id BIGINT, approver1_time DATETIME, approver2_id BIGINT,
 approver2_time DATETIME, credential_token VARCHAR(128), credential_expire_time DATETIME, traced_doctor VARCHAR(100),
 traced_user_id BIGINT, trace_used TINYINT DEFAULT 0, linkable_tag VARCHAR(128), chain_tx_hash VARCHAR(200),
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP);

CREATE TABLE IF NOT EXISTS medical_attachment (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, owner_type VARCHAR(30) NOT NULL, owner_id BIGINT NOT NULL,
 patient_id BIGINT NOT NULL, uploader_id BIGINT NOT NULL, original_name VARCHAR(255) NOT NULL,
 content_type VARCHAR(100) NOT NULL, plain_size BIGINT NOT NULL, object_key VARCHAR(255) NOT NULL UNIQUE,
 encrypted_data_key VARCHAR(500) NOT NULL, iv VARCHAR(100) NOT NULL, sm3_hash VARCHAR(128) NOT NULL,
 status VARCHAR(20) DEFAULT 'ACTIVE', create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 INDEX idx_attachment_owner(owner_type,owner_id,status),
 CONSTRAINT fk_attachment_patient FOREIGN KEY (patient_id) REFERENCES patient(id),
 CONSTRAINT fk_attachment_uploader FOREIGN KEY (uploader_id) REFERENCES sys_user(id));
