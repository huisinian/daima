-- ============================================
-- 基于联盟链与国密算法的AI医疗隐私计算转诊平台
-- 数据库初始化脚本
-- ============================================

CREATE DATABASE IF NOT EXISTS medical_referral DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE medical_referral;

-- 1. 用户表
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码(BCrypt)',
    `real_name` VARCHAR(50) NOT NULL COMMENT '真实姓名',
    `role` VARCHAR(20) NOT NULL COMMENT '角色: PATIENT/DOCTOR/SUPERVISOR',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `enabled` TINYINT(1) DEFAULT 1 COMMENT '是否启用',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_role` (`role`)
) ENGINE=InnoDB COMMENT='用户表';

-- 2. 患者扩展表
DROP TABLE IF EXISTS `patient`;
CREATE TABLE `patient` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL UNIQUE COMMENT '关联用户ID',
    `public_key` TEXT NOT NULL COMMENT 'SM2公钥',
    `private_key` TEXT NOT NULL COMMENT 'SM2私钥(加密存储)',
    `face_feature` TEXT DEFAULT NULL COMMENT '人脸特征数据',
    `face_image_url` VARCHAR(500) DEFAULT NULL COMMENT '人脸注册照片URL',
    `id_card` VARCHAR(20) DEFAULT NULL COMMENT '身份证号',
    `gender` VARCHAR(4) DEFAULT NULL COMMENT '性别',
    `birth_date` DATE DEFAULT NULL COMMENT '出生日期',
    `address` VARCHAR(255) DEFAULT NULL COMMENT '地址',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (`user_id`) REFERENCES `sys_user`(`id`)
) ENGINE=InnoDB COMMENT='患者扩展表';

-- 3. 医院表
DROP TABLE IF EXISTS `hospital`;
CREATE TABLE `hospital` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL COMMENT '医院名称',
    `level` VARCHAR(20) DEFAULT NULL COMMENT '医院等级(三甲/三乙/二甲)',
    `specialties` VARCHAR(500) DEFAULT NULL COMMENT '优势专科(JSON数组)',
    `latitude` DOUBLE NOT NULL COMMENT '纬度',
    `longitude` DOUBLE NOT NULL COMMENT '经度',
    `address` VARCHAR(255) DEFAULT NULL COMMENT '地址',
    `waiting_count` INT DEFAULT 0 COMMENT '当前候诊人数',
    `cure_rate` DECIMAL(5,4) DEFAULT 0 COMMENT '治愈率',
    `bed_total` INT DEFAULT 0 COMMENT '总床位数',
    `bed_available` INT DEFAULT 0 COMMENT '可用床位数',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '联系电话',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='医院表';

-- 4. 病历表
DROP TABLE IF EXISTS `medical_record`;
CREATE TABLE `medical_record` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `patient_id` BIGINT NOT NULL COMMENT '患者ID',
    `doctor_id` BIGINT DEFAULT NULL COMMENT '录入医生ID',
    `record_type` VARCHAR(20) NOT NULL COMMENT '类型: OUTPATIENT/INPATIENT/EMERGENCY',
    `encrypted_content` TEXT NOT NULL COMMENT 'SM4加密后的病历内容',
    `iv` VARCHAR(64) NOT NULL COMMENT 'SM4加密IV',
    `sm4_key` VARCHAR(256) NOT NULL COMMENT '加密后的SM4工作密钥',
    `sm3_hash` VARCHAR(128) NOT NULL COMMENT 'SM3摘要哈希',
    `chain_tx_hash` VARCHAR(200) DEFAULT NULL COMMENT '链上交易哈希',
    `status` VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE/ARCHIVED',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_patient` (`patient_id`),
    INDEX `idx_chain_tx` (`chain_tx_hash`),
    FOREIGN KEY (`patient_id`) REFERENCES `patient`(`id`)
) ENGINE=InnoDB COMMENT='病历表';

-- 5. 转诊单表
DROP TABLE IF EXISTS `referral_order`;
CREATE TABLE `referral_order` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_no` VARCHAR(64) NOT NULL UNIQUE COMMENT '转诊单号',
    `from_doctor_id` BIGINT NOT NULL COMMENT '发起医生ID',
    `from_hospital_id` BIGINT DEFAULT NULL COMMENT '转出医院ID',
    `to_doctor_id` BIGINT DEFAULT NULL COMMENT '接收医生ID',
    `to_hospital_id` BIGINT DEFAULT NULL COMMENT '接收医院ID',
    `patient_id` BIGINT NOT NULL COMMENT '患者ID',
    `record_id` BIGINT DEFAULT NULL COMMENT '关联病历ID',
    `referral_type` VARCHAR(20) NOT NULL COMMENT '类型: NORMAL/EMERGENCY',
    `status` VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态: PENDING→ACCEPTED→ADMITTED / REJECTED',
    `reason` TEXT DEFAULT NULL COMMENT '转诊原因',
    `diagnosis` TEXT DEFAULT NULL COMMENT '诊断摘要',
    `qr_code` VARCHAR(500) DEFAULT NULL COMMENT '转诊二维码内容',
    `qr_used` TINYINT(1) DEFAULT 0 COMMENT '二维码是否已使用',
    `chain_tx_hash` VARCHAR(200) DEFAULT NULL COMMENT '链上交易哈希',
    `gps_latitude` DOUBLE DEFAULT NULL COMMENT '发起GPS纬度(紧急)',
    `gps_longitude` DOUBLE DEFAULT NULL COMMENT '发起GPS经度(紧急)',
    `emergency_category` VARCHAR(50) DEFAULT NULL COMMENT '紧急病情类别',
    `recommend_hospitals` TEXT DEFAULT NULL COMMENT '推荐医院JSON(紧急)',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_patient` (`patient_id`),
    INDEX `idx_from_doctor` (`from_doctor_id`),
    INDEX `idx_status` (`status`),
    FOREIGN KEY (`patient_id`) REFERENCES `patient`(`id`)
) ENGINE=InnoDB COMMENT='转诊单表';

-- 6. 操作日志表
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL COMMENT '操作人ID',
    `operation_type` VARCHAR(50) NOT NULL COMMENT '操作类型: VIEW_RECORD/CREATE_REFERRAL/ACCEPT_REFERRAL/VERIFY_FACE/SIGN/...',
    `target_type` VARCHAR(50) DEFAULT NULL COMMENT '操作对象类型',
    `target_id` BIGINT DEFAULT NULL COMMENT '操作对象ID',
    `detail` TEXT DEFAULT NULL COMMENT '操作详情JSON',
    `ring_signature` TEXT DEFAULT NULL COMMENT '环签名数据',
    `chain_tx_hash` VARCHAR(200) DEFAULT NULL COMMENT '链上交易哈希',
    `ip_address` VARCHAR(50) DEFAULT NULL COMMENT '操作IP',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_user` (`user_id`),
    INDEX `idx_operation` (`operation_type`),
    INDEX `idx_target` (`target_type`, `target_id`),
    FOREIGN KEY (`user_id`) REFERENCES `sys_user`(`id`)
) ENGINE=InnoDB COMMENT='操作日志表';

-- ============================================
-- 初始化预设数据
-- ============================================

-- 预设用户(密码均为 123456 的BCrypt加密)
INSERT INTO `sys_user` (`username`, `password`, `real_name`, `role`, `phone`) VALUES
('patient1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh', '张三', 'PATIENT', '13800000001'),
('patient2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh', '李四', 'PATIENT', '13800000002'),
('patient3', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh', '王五', 'PATIENT', '13800000003'),
('doctor1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh', '刘医生', 'DOCTOR', '13900000001'),
('doctor2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh', '陈医生', 'DOCTOR', '13900000002'),
('supervisor1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh', '监管员赵', 'SUPERVISOR', '13700000001');

-- 预设患者扩展信息(公私钥占位 - 由 DataInitializer 自动检测并生成真实密钥)
INSERT INTO `patient` (`user_id`, `public_key`, `private_key`, `gender`, `birth_date`) VALUES
(1, 'PLACEHOLDER_PUBLIC_KEY', 'PLACEHOLDER_PRIVATE_KEY', '男', '1985-03-15'),
(2, 'PLACEHOLDER_PUBLIC_KEY', 'PLACEHOLDER_PRIVATE_KEY', '女', '1990-07-20'),
(3, 'PLACEHOLDER_PUBLIC_KEY', 'PLACEHOLDER_PRIVATE_KEY', '男', '1978-11-08');

-- 预设医院
INSERT INTO `hospital` (`name`, `level`, `specialties`, `latitude`, `longitude`, `address`, `waiting_count`, `cure_rate`, `bed_total`, `bed_available`, `phone`) VALUES
('市中心人民医院', '三甲', '["心血管","神经内科","骨科","肿瘤科"]', 30.5728, 104.0668, '市中心人民路100号', 45, 0.9530, 1200, 86, '028-80000001'),
('市第二人民医院', '三乙', '["呼吸内科","消化内科","儿科","急诊医学"]', 30.5828, 104.0768, '市南区建设路200号', 28, 0.9120, 800, 120, '028-80000002');
