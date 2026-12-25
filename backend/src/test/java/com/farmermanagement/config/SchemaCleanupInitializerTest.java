package com.farmermanagement.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SchemaCleanupInitializerTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private SchemaCleanupInitializer initializer;

    @Test
    void run_dropsLegacyVersionColumnsIfPresent() {
        initializer.run();

        verify(jdbcTemplate).execute("ALTER TABLE IF EXISTS collateral_assets DROP COLUMN IF EXISTS version");
        verify(jdbcTemplate).execute("ALTER TABLE IF EXISTS loans DROP COLUMN IF EXISTS version");
    }
}
