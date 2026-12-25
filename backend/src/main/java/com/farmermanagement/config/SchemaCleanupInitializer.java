package com.farmermanagement.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Drops legacy optimistic-locking version columns that may still exist in older databases
 * (for example, after removing @Version from Loan and CollateralAsset while using ddl-auto=update).
 */
@Component
@Order(0)
@RequiredArgsConstructor
public class SchemaCleanupInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        jdbcTemplate.execute("ALTER TABLE IF EXISTS collateral_assets DROP COLUMN IF EXISTS version");
        jdbcTemplate.execute("ALTER TABLE IF EXISTS loans DROP COLUMN IF EXISTS version");
        jdbcTemplate.execute("ALTER TABLE IF EXISTS collateral_assets DROP CONSTRAINT IF EXISTS collateral_assets_asset_type_check");
        jdbcTemplate.execute("ALTER TABLE IF EXISTS collateral_assets ADD CONSTRAINT collateral_assets_asset_type_check CHECK (asset_type IN ('LAND', 'LIVESTOCK', 'BEEHIVE', 'HOUSE', 'OTHER'))");
    }
}
