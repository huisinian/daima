package com.referral.config;

import com.referral.service.CryptoKeyMigrationService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CryptoKeyMigrationRunnerTest {
    @Test
    void delegatesOneTimeMigrationAtStartup() throws Exception {
        CryptoKeyMigrationService migrationService = mock(CryptoKeyMigrationService.class);
        new CryptoKeyMigrationRunner(migrationService).run(null);
        verify(migrationService).migrate();
    }
}
