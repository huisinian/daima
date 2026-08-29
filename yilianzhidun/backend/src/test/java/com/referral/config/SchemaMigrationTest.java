package com.referral.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.Connection;
import java.sql.DriverManager;

class SchemaMigrationTest {
    @Test
    void schemaCanInitializeCleanDatabase() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:schema-validation;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "")) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("schema.sql"));
        }
    }
}
