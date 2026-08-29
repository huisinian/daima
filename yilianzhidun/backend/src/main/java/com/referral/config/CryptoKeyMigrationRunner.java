package com.referral.config;

import com.referral.service.CryptoKeyMigrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "medical.crypto.migration-enabled", havingValue = "true")
public class CryptoKeyMigrationRunner implements ApplicationRunner {
    private final CryptoKeyMigrationService migrationService;

    @Override
    public void run(ApplicationArguments args) {
        migrationService.migrate();
    }
}
