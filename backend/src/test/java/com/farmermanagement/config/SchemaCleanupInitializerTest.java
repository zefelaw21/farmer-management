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
    void run_dropsLegacyVersionColumnsAndRefreshesCheckConstraints() {
        initializer.run();

        verify(jdbcTemplate).execute("ALTER TABLE IF EXISTS collateral_assets DROP COLUMN IF EXISTS version");
        verify(jdbcTemplate).execute("ALTER TABLE IF EXISTS loans DROP COLUMN IF EXISTS version");
        verify(jdbcTemplate).execute("ALTER TABLE IF EXISTS collateral_assets DROP CONSTRAINT IF EXISTS collateral_assets_asset_type_check");
        verify(jdbcTemplate).execute("ALTER TABLE IF EXISTS collateral_assets ADD CONSTRAINT collateral_assets_asset_type_check CHECK (asset_type IN ('LAND', 'LIVESTOCK', 'BEEHIVE', 'HOUSE', 'OTHER'))");
    }
}
