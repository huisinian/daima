package com.referral;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MedicalReferralApplication {
    public static void main(String[] args) {
        SpringApplication.run(MedicalReferralApplication.class, args);
        System.out.println("========================================");
        System.out.println("  医疗隐私计算转诊平台启动成功!");
        System.out.println("  API文档: http://localhost:8081/doc.html");
        System.out.println("========================================");
    }
}
