# Farmer Management System — Shared Database Design

## 1. General database rules

- Database: PostgreSQL (`farmers_profile`).
- Backend: Spring Boot, Java, Spring Data JPA, Hibernate.
- Primary keys: `UUID`, except where a table uses a clearly defined numeric sequence.
- Use `BIGINT` for numeric quantities and `NUMERIC(15,2)` for money and values.
- Use `DATE` for dates and `TIMESTAMP` for date and time.
- Use `BOOLEAN` for true/false values.
- Use `TEXT` for long descriptions.
- Use `VARCHAR(n)` for limited text.
- Use `JSONB` only for flexible data such as audit values and offline sync payloads.
- Add `created_at` and `updated_at` where appropriate.
- Use foreign keys for relationships.
- Use unique constraints for usernames, phone numbers where required, codes, and other unique identifiers.
- Do not create duplicate tables or entities for the same concept.
- Use Java enums for fixed status and category values.
- Hibernate creates and updates tables from Java entities using `spring.jpa.hibernate.ddl-auto=update`. Do not use Flyway or Liquibase.

## 2. Users and roles

### `users`
- `id UUID PRIMARY KEY`
- `full_name VARCHAR(150) NOT NULL`
- `username VARCHAR(80) UNIQUE NOT NULL`
- `password VARCHAR(255) NOT NULL`
- `phone_number VARCHAR(20) UNIQUE`
- `email VARCHAR(150)`
- `is_active BOOLEAN NOT NULL`
- `created_at TIMESTAMP`
- `updated_at TIMESTAMP`

### `roles`
- `id UUID PRIMARY KEY`
- `name VARCHAR(50) UNIQUE NOT NULL`

Allowed role names:
`SUPER_ADMIN`, `DA`, `FARMER`, `BANK_SUPER_OFFICER`, `BANK_SUB_OFFICER`.

### `user_roles`
- `id UUID PRIMARY KEY`
- `user_id UUID NOT NULL FK -> users.id`
- `role_id UUID NOT NULL FK -> roles.id`
- Unique combination: `user_id + role_id`.

## 3. Administrative locations and DA assignment

### `regions`
- `id UUID PRIMARY KEY`
- `name VARCHAR(120) NOT NULL UNIQUE`
- `created_at TIMESTAMP`

### `zones`
- `id UUID PRIMARY KEY`
- `name VARCHAR(120) NOT NULL`
- `region_id UUID NOT NULL FK -> regions.id`

### `woredas`
- `id UUID PRIMARY KEY`
- `name VARCHAR(120) NOT NULL`
- `zone_id UUID NOT NULL FK -> zones.id`

### `kebeles`
- `id UUID PRIMARY KEY`
- `name VARCHAR(120) NOT NULL`
- `kebele_code VARCHAR(50) UNIQUE NOT NULL`
- `woreda_id UUID NOT NULL FK -> woredas.id`
- `current_da_user_id UUID FK -> users.id`
- `created_at TIMESTAMP`

### `da_assignments`
- `id UUID PRIMARY KEY`
- `da_user_id UUID NOT NULL FK -> users.id`
- `kebele_id UUID NOT NULL FK -> kebeles.id`
- `assigned_by UUID FK -> users.id`
- `start_date DATE NOT NULL`
- `end_date DATE`
- `is_current BOOLEAN NOT NULL`

## 4. Farmer registration and identification

### `farmers`
- `id UUID PRIMARY KEY`
- `first_name VARCHAR(100) NOT NULL`
- `middle_name VARCHAR(100)`
- `last_name VARCHAR(100)`
- `gender VARCHAR(20)`
- `date_of_birth DATE`
- `marital_status VARCHAR(30)`
- `education_level VARCHAR(80)`
- `occupation VARCHAR(100)`
- `primary_phone VARCHAR(20)`
- `registration_date DATE NOT NULL`
- `registered_by UUID FK -> users.id`
- `current_kebele_id UUID NOT NULL FK -> kebeles.id`
- `profile_photo VARCHAR(500)`
- `id_card_photo VARCHAR(500)`
- `status VARCHAR(30) NOT NULL`
- `deleted_at TIMESTAMP`
- `deleted_by UUID FK -> users.id`
- `created_at TIMESTAMP`
- `updated_at TIMESTAMP`

### `farmer_identifiers`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `kebele_id UUID NOT NULL FK -> kebeles.id`
- `sequence_number BIGINT NOT NULL`
- `farmer_code VARCHAR(150) UNIQUE NOT NULL`
- `status VARCHAR(30) NOT NULL`
- `issued_at TIMESTAMP NOT NULL`
- `ended_at TIMESTAMP`
- `is_current BOOLEAN NOT NULL`

Identifier format: `FARMER-KEBELEID-ET-FARMERID` (sequence unique within each Kebele).

### `farmer_contacts`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `phone_number VARCHAR(20) NOT NULL`
- `contact_owner_name VARCHAR(150)`
- `relationship VARCHAR(50)`
- `is_primary BOOLEAN NOT NULL`

### `farmer_houses`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `house_type VARCHAR(80)`
- `ownership_status VARCHAR(50)`
- `description TEXT`
- `estimated_value NUMERIC(15,2)`

## 5. Family members

### `family_members`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `full_name VARCHAR(150) NOT NULL`
- `gender VARCHAR(20)`
- `date_of_birth DATE`
- `relationship VARCHAR(50)`
- `phone_number VARCHAR(20)`
- `is_alive BOOLEAN NOT NULL`
- `created_at TIMESTAMP`

### `family_member_events`
- `id UUID PRIMARY KEY`
- `family_member_id UUID NOT NULL FK -> family_members.id`
- `event_type VARCHAR(50) NOT NULL`
- `event_date DATE NOT NULL`
- `description TEXT`
- `recorded_by UUID FK -> users.id`

## 6. Land and crops

### `land_plots`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `land_name VARCHAR(120)`
- `area_size NUMERIC(15,2) NOT NULL`
- `area_unit VARCHAR(30) NOT NULL`
- `latitude NUMERIC(10,7)`
- `longitude NUMERIC(10,7)`
- `location_description TEXT`
- `ownership_type VARCHAR(50)`
- `current_status VARCHAR(50)`
- `registered_at TIMESTAMP`

### `land_crops`
- `id UUID PRIMARY KEY`
- `land_plot_id UUID NOT NULL FK -> land_plots.id`
- `crop_name VARCHAR(100) NOT NULL`
- `season VARCHAR(50)`
- `start_date DATE`
- `end_date DATE`

### `land_documents`
- `id UUID PRIMARY KEY`
- `land_plot_id UUID NOT NULL FK -> land_plots.id`
- `document_type VARCHAR(80)`
- `file_path VARCHAR(500) NOT NULL`
- `uploaded_at TIMESTAMP`

## 7. Production

### `production_records`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `land_plot_id UUID FK -> land_plots.id`
- `livestock_id UUID FK -> livestock.id`
- `beehive_id UUID FK -> beehives.id`
- `product_name VARCHAR(120) NOT NULL`
- `production_type VARCHAR(80)`
- `quantity NUMERIC(15,2) NOT NULL`
- `unit VARCHAR(30) NOT NULL`
- `production_date DATE NOT NULL`
- `season VARCHAR(50)`
- `total_cost NUMERIC(15,2)`
- `total_revenue NUMERIC(15,2)`
- `profit NUMERIC(15,2)`
- `recorded_by UUID FK -> users.id`
- `created_at TIMESTAMP`

## 8. Livestock

### `livestock_types`
- `id UUID PRIMARY KEY`
- `name VARCHAR(100) NOT NULL UNIQUE`
- `category VARCHAR(80)`

### `livestock`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `livestock_type_id UUID NOT NULL FK -> livestock_types.id`
- `breed VARCHAR(100)`
- `purpose VARCHAR(80)`
- `quantity BIGINT NOT NULL`
- `condition VARCHAR(50)`
- `unit_value NUMERIC(15,2)`
- `total_value NUMERIC(15,2)`
- `registered_at TIMESTAMP`

### `livestock_events`
- `id UUID PRIMARY KEY`
- `livestock_id UUID NOT NULL FK -> livestock.id`
- `event_type VARCHAR(50) NOT NULL`
- `quantity BIGINT NOT NULL`
- `event_date DATE NOT NULL`
- `unit_value NUMERIC(15,2)`
- `description TEXT`
- `recorded_by UUID FK -> users.id`

### `livestock_products`
- `id UUID PRIMARY KEY`
- `livestock_id UUID NOT NULL FK -> livestock.id`
- `product_type VARCHAR(100) NOT NULL`
- `quantity NUMERIC(15,2) NOT NULL`
- `unit VARCHAR(30)`
- `recorded_at TIMESTAMP`

## 9. Beekeeping

### `beehives`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `hive_type VARCHAR(80)`
- `quantity BIGINT NOT NULL`
- `condition VARCHAR(50)`
- `unit_value NUMERIC(15,2)`
- `total_value NUMERIC(15,2)`
- `registered_at TIMESTAMP`

### `beehive_events`
- `id UUID PRIMARY KEY`
- `beehive_id UUID NOT NULL FK -> beehives.id`
- `event_type VARCHAR(50) NOT NULL`
- `quantity BIGINT NOT NULL`
- `event_date DATE NOT NULL`
- `description TEXT`

### `honey_production`
- `id UUID PRIMARY KEY`
- `beehive_id UUID NOT NULL FK -> beehives.id`
- `quantity NUMERIC(15,2) NOT NULL`
- `unit VARCHAR(30)`
- `production_date DATE NOT NULL`
- `estimated_value NUMERIC(15,2)`

## 10. Other farmer assets

### `other_assets`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `asset_name VARCHAR(120) NOT NULL`
- `category VARCHAR(80)`
- `description TEXT`
- `quantity BIGINT`
- `estimated_value NUMERIC(15,2)`
- `condition VARCHAR(50)`
- `registered_at TIMESTAMP`

### `other_asset_photos`
- `id UUID PRIMARY KEY`
- `other_asset_id UUID NOT NULL FK -> other_assets.id`
- `photo_path VARCHAR(500) NOT NULL`
- `uploaded_at TIMESTAMP`

## 11. Collateral and market prices

### `collateral_assets`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `asset_type VARCHAR(30) NOT NULL`
- `land_plot_id UUID FK -> land_plots.id`
- `livestock_id UUID FK -> livestock.id`
- `beehive_id UUID FK -> beehives.id`
- `other_asset_id UUID FK -> other_assets.id`
- `estimated_value NUMERIC(15,2)`
- `current_value NUMERIC(15,2)`
- `status VARCHAR(20) NOT NULL`
- `created_at TIMESTAMP`
- `updated_at TIMESTAMP`

### `collateral_value_history`
- `id UUID PRIMARY KEY`
- `collateral_asset_id UUID NOT NULL FK -> collateral_assets.id`
- `old_value NUMERIC(15,2)`
- `new_value NUMERIC(15,2) NOT NULL`
- `changed_by UUID FK -> users.id`
- `change_date TIMESTAMP NOT NULL`
- `reason TEXT`

### `market_prices`
- `id UUID PRIMARY KEY`
- `item_name VARCHAR(120) NOT NULL`
- `category VARCHAR(80)`
- `unit VARCHAR(30) NOT NULL`
- `price NUMERIC(15,2) NOT NULL`
- `currency VARCHAR(10) NOT NULL DEFAULT 'ETB'`
- `region_id UUID FK -> regions.id`
- `woreda_id UUID FK -> woredas.id`
- `updated_by UUID FK -> users.id`
- `updated_at TIMESTAMP`

### `market_price_history`
- `id UUID PRIMARY KEY`
- `market_price_id UUID NOT NULL FK -> market_prices.id`
- `old_price NUMERIC(15,2)`
- `new_price NUMERIC(15,2) NOT NULL`
- `changed_by UUID FK -> users.id`
- `changed_at TIMESTAMP NOT NULL`
- `reason TEXT`

### `price_suggestions`
- `id UUID PRIMARY KEY`
- `item_name VARCHAR(120) NOT NULL`
- `category VARCHAR(80)`
- `unit VARCHAR(30) NOT NULL`
- `suggested_price NUMERIC(15,2) NOT NULL`
- `suggested_by UUID FK -> users.id`
- `kebele_id UUID FK -> kebeles.id`
- `status VARCHAR(30) NOT NULL`
- `admin_comment TEXT`
- `reviewed_by UUID FK -> users.id`
- `created_at TIMESTAMP`
- `reviewed_at TIMESTAMP`

## 12. Banks and branches

### `banks`
- `id UUID PRIMARY KEY`
- `bank_name VARCHAR(150) NOT NULL`
- `bank_code VARCHAR(50) UNIQUE`
- `address TEXT`
- `phone_number VARCHAR(20)`
- `is_active BOOLEAN NOT NULL`

### `bank_branches`
- `id UUID PRIMARY KEY`
- `bank_id UUID NOT NULL FK -> banks.id`
- `branch_name VARCHAR(150) NOT NULL`
- `branch_code VARCHAR(50)`
- `address TEXT`
- `phone_number VARCHAR(20)`
- `is_active BOOLEAN NOT NULL`

### `bank_officer_profiles`
- `id UUID PRIMARY KEY`
- `user_id UUID NOT NULL FK -> users.id`
- `bank_id UUID NOT NULL FK -> banks.id`
- `branch_id UUID NOT NULL FK -> bank_branches.id`
- `officer_type VARCHAR(30) NOT NULL`
- `is_active BOOLEAN NOT NULL`

## 13. Loan applications and loans

### `loan_applications`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `bank_id UUID NOT NULL FK -> banks.id`
- `branch_id UUID NOT NULL FK -> bank_branches.id`
- `requested_amount NUMERIC(15,2) NOT NULL`
- `purpose TEXT`
- `application_date DATE NOT NULL`
- `status VARCHAR(30) NOT NULL`
- `reviewed_by UUID FK -> users.id`
- `reviewed_at TIMESTAMP`
- `rejection_reason TEXT`

### `loans`
- `id UUID PRIMARY KEY`
- `application_id UUID NOT NULL UNIQUE FK -> loan_applications.id`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `bank_id UUID NOT NULL FK -> banks.id`
- `originating_branch_id UUID NOT NULL FK -> bank_branches.id`
- `approved_amount NUMERIC(15,2) NOT NULL`
- `interest_rate NUMERIC(7,4) NOT NULL`
- `loan_term_months INTEGER NOT NULL`
- `disbursement_date DATE`
- `due_date DATE`
- `total_payable NUMERIC(15,2)`
- `paid_amount NUMERIC(15,2) NOT NULL`
- `outstanding_balance NUMERIC(15,2) NOT NULL`
- `status VARCHAR(30) NOT NULL`
- `approved_by UUID FK -> users.id`
- `created_at TIMESTAMP`

### `loan_repayment_schedules`
- `id UUID PRIMARY KEY`
- `loan_id UUID NOT NULL FK -> loans.id`
- `installment_number INTEGER NOT NULL`
- `due_date DATE NOT NULL`
- `principal_amount NUMERIC(15,2) NOT NULL`
- `interest_amount NUMERIC(15,2) NOT NULL`
- `total_amount NUMERIC(15,2) NOT NULL`
- `paid_amount NUMERIC(15,2) NOT NULL`
- `status VARCHAR(30) NOT NULL`

### `loan_collaterals`
- `id UUID PRIMARY KEY`
- `loan_id UUID NOT NULL FK -> loans.id`
- `collateral_asset_id UUID NOT NULL FK -> collateral_assets.id`
- `locked_value NUMERIC(15,2) NOT NULL`
- `locked_quantity BIGINT`
- `locked_at TIMESTAMP NOT NULL`
- `released_at TIMESTAMP`
- `status VARCHAR(30) NOT NULL`

## 14. Repayments

### `repayments`
- `id UUID PRIMARY KEY`
- `loan_id UUID NOT NULL FK -> loans.id`
- `received_at_branch_id UUID NOT NULL FK -> bank_branches.id`
- `accepted_by UUID NOT NULL FK -> users.id`
- `amount NUMERIC(15,2) NOT NULL`
- `payment_date TIMESTAMP NOT NULL`
- `payment_method VARCHAR(50)`
- `reference_number VARCHAR(100)`
- `notes TEXT`
- `created_at TIMESTAMP`

### `repayment_allocations`
- `id UUID PRIMARY KEY`
- `repayment_id UUID NOT NULL FK -> repayments.id`
- `schedule_id UUID NOT NULL FK -> loan_repayment_schedules.id`
- `allocated_amount NUMERIC(15,2) NOT NULL`

## 15. Farmer transfers

### `farmer_transfers`
- `id UUID PRIMARY KEY`
- `farmer_id UUID NOT NULL FK -> farmers.id`
- `old_kebele_id UUID NOT NULL FK -> kebeles.id`
- `new_kebele_id UUID NOT NULL FK -> kebeles.id`
- `old_da_id UUID FK -> users.id`
- `new_da_id UUID FK -> users.id`
- `requested_by UUID FK -> users.id`
- `approved_by UUID FK -> users.id`
- `request_date TIMESTAMP NOT NULL`
- `approval_date TIMESTAMP`
- `status VARCHAR(30) NOT NULL`
- `reason TEXT`

## 16. Notifications and announcements

### `notifications`
- `id UUID PRIMARY KEY`
- `user_id UUID NOT NULL FK -> users.id`
- `title VARCHAR(150) NOT NULL`
- `message TEXT NOT NULL`
- `notification_type VARCHAR(50)`
- `related_entity_type VARCHAR(80)`
- `related_entity_id UUID`
- `is_read BOOLEAN NOT NULL`
- `created_at TIMESTAMP`

### `announcements`
- `id UUID PRIMARY KEY`
- `title VARCHAR(150) NOT NULL`
- `message TEXT NOT NULL`
- `created_by UUID FK -> users.id`
- `target_role VARCHAR(50)`
- `target_kebele_id UUID FK -> kebeles.id`
- `target_bank_id UUID FK -> banks.id`
- `start_date TIMESTAMP`
- `end_date TIMESTAMP`
- `created_at TIMESTAMP`

### `announcement_reads`
- `id UUID PRIMARY KEY`
- `announcement_id UUID NOT NULL FK -> announcements.id`
- `user_id UUID NOT NULL FK -> users.id`
- `read_at TIMESTAMP`

## 17. Audit and offline synchronization

### `audit_logs`
- `id UUID PRIMARY KEY`
- `user_id UUID FK -> users.id`
- `action VARCHAR(100) NOT NULL`
- `entity_name VARCHAR(100) NOT NULL`
- `entity_id UUID`
- `old_values JSONB`
- `new_values JSONB`
- `ip_address VARCHAR(60)`
- `created_at TIMESTAMP`

### `sync_records`
- `id UUID PRIMARY KEY`
- `user_id UUID NOT NULL FK -> users.id`
- `device_id VARCHAR(150)`
- `operation_type VARCHAR(50) NOT NULL`
- `entity_name VARCHAR(100) NOT NULL`
- `entity_id UUID`
- `payload JSONB`
- `status VARCHAR(30) NOT NULL`
- `retry_count INTEGER NOT NULL`
- `error_message TEXT`
- `created_at TIMESTAMP`
- `synced_at TIMESTAMP`

### `backup_records`
- `id UUID PRIMARY KEY`
- `file_name VARCHAR(255) NOT NULL`
- `file_path VARCHAR(500) NOT NULL`
- `backup_type VARCHAR(50)`
- `backup_size BIGINT`
- `created_by UUID FK -> users.id`
- `status VARCHAR(30)`
- `created_at TIMESTAMP`
