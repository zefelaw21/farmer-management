# Shared System Database and API Contract

## 1. General System Rules
- **Database**: PostgreSQL 16 (`farmers_profile`), managed by Hibernate (`spring.jpa.hibernate.ddl-auto=update`). Do not use Flyway or Liquibase.
- **Primary Keys**: `UUID` for all tables (`GenerationType.UUID`).
- **Standard Types**: `BIGINT` (`Long`) for discrete quantities, `NUMERIC(15,2)` (`BigDecimal`) for monetary values and decimal measurements, `DATE` (`LocalDate`), `TIMESTAMP` (`LocalDateTime`), `BOOLEAN` (`Boolean`), `TEXT`, `VARCHAR(n)`, and `JSONB` (audit values and offline sync payloads).
- **Protected Common Packages (do not modify without team agreement)**:
  `com.farmermanagement.config`, `com.farmermanagement.security`, `com.farmermanagement.common`, `com.farmermanagement.auth`, `com.farmermanagement.user`, `com.farmermanagement.location`, `com.farmermanagement.notification`, `com.farmermanagement.audit`.
- **Module Ownership**:
  - **Farmer & Agricultural Management Modules**: `farmer`, `family`, `land`, `production`, `livestock`, `beekeeping`, `asset`, `collateral`, `marketprice`, `transfer`, `sync`.
  - **Bank & Finance Modules (Developer 2 / separate copy)**: `bank`, `loan`, `repayment` (must import `com.farmermanagement.farmer.entity.Farmer` and `com.farmermanagement.collateral.entity.CollateralAsset` without creating duplicate entities).

## 2. Standard Error Response & Validation Rules
All errors return `com.farmermanagement.common.response.ApiErrorResponse` handled by `com.farmermanagement.common.exception.GlobalExceptionHandler`:
```json
{
  "timestamp": "2026-12-16T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/farmers",
  "validationErrors": {
    "firstName": "must not be blank"
  }
}
```
HTTP Status Mapping: `400` (`BusinessRuleException`, Bean Validation `@Valid`, malformed JSON/params), `401` (`UnauthorizedException`, `AuthenticationException`), `403` (`ForbiddenOperationException`, `AccessDeniedException`), `404` (`ResourceNotFoundException`), `409` (`ConflictException`, `DataIntegrityViolationException`), `500` (unexpected server error).

## 3. Roles and Permissions
Roles (`com.farmermanagement.auth.entity.RoleName` in `roles.name`):
- `SUPER_ADMIN`: Full administrative control (users, locations, DA assignments, farmer restore/permanent delete, official market prices, price suggestion review, announcements, audit logs, backups, dashboard).
- `DA`: Kebele-scoped Development Agent (register/update/soft-delete farmers and agricultural records only in assigned Kebele, submit price suggestions, request/approve Kebele transfers, queue/sync offline records).
- `FARMER`: Read-only farmer-facing access via identifier (`GET /api/farmer-view/{farmerCode}`).
- `BANK_SUPER_OFFICER` & `BANK_SUB_OFFICER`: Bank-scoped officers (lookup farmers by active `farmerCode`, view permitted farmer profile/assets/collateral `FREE`/`LOCKED` status without accessing other banks' private loan data; own `bank`/`loan`/`repayment` endpoints managed by Bank Developer).

## 4. Database Tables, Entities, Packages & Relationships

### 4.1 Auth & User (Protected)
| Table | Entity (Package) | Columns & PostgreSQL Types | Constraints & Relationships |
|---|---|---|---|
| `users` | `User` (`com.farmermanagement.user.entity`) | `id UUID PK`, `full_name VARCHAR(150) NOT NULL`, `username VARCHAR(80) UNIQUE NOT NULL`, `password VARCHAR(255) NOT NULL`, `phone_number VARCHAR(20) UNIQUE`, `email VARCHAR(150)`, `is_active BOOLEAN NOT NULL`, `created_at TIMESTAMP`, `updated_at TIMESTAMP` | Unique `username`, `phone_number` |
| `roles` | `Role` (`com.farmermanagement.auth.entity`) | `id UUID PK`, `name VARCHAR(50) UNIQUE NOT NULL` | Enum `RoleName` |
| `user_roles` | `UserRole` (`com.farmermanagement.auth.entity`) | `id UUID PK`, `user_id UUID NOT NULL FK`, `role_id UUID NOT NULL FK` | ManyToOne `User`, `Role`; Unique `(user_id, role_id)` |

### 4.2 Locations & DA Assignments (Protected)
| Table | Entity (Package) | Columns & PostgreSQL Types | Constraints & Relationships |
|---|---|---|---|
| `regions` | `Region` (`com.farmermanagement.location.entity`) | `id UUID PK`, `name VARCHAR(120) UNIQUE NOT NULL`, `created_at TIMESTAMP` | 1:N `zones` |
| `zones` | `Zone` (`com.farmermanagement.location.entity`) | `id UUID PK`, `name VARCHAR(120) NOT NULL`, `region_id UUID NOT NULL FK` | ManyToOne `Region` |
| `woredas` | `Woreda` (`com.farmermanagement.location.entity`) | `id UUID PK`, `name VARCHAR(120) NOT NULL`, `zone_id UUID NOT NULL FK` | ManyToOne `Zone` |
| `kebeles` | `Kebele` (`com.farmermanagement.location.entity`) | `id UUID PK`, `name VARCHAR(120) NOT NULL`, `kebele_code VARCHAR(50) UNIQUE NOT NULL`, `woreda_id UUID NOT NULL FK`, `current_da_user_id UUID FK`, `created_at TIMESTAMP` | ManyToOne `Woreda`, `User` |
| `da_assignments` | `DaAssignment` (`com.farmermanagement.location.entity`) | `id UUID PK`, `da_user_id UUID NOT NULL FK`, `kebele_id UUID NOT NULL FK`, `assigned_by UUID FK`, `start_date DATE NOT NULL`, `end_date DATE`, `is_current BOOLEAN NOT NULL` | ManyToOne `User`, `Kebele`, `User` |

### 4.3 Farmer & Family (`farmer`, `family`)
| Table | Entity (Package) | Columns & PostgreSQL Types | Constraints & Relationships |
|---|---|---|---|
| `farmers` | `Farmer` (`com.farmermanagement.farmer.entity`) | `id UUID PK`, `first_name VARCHAR(100) NOT NULL`, `middle_name VARCHAR(100)`, `last_name VARCHAR(100)`, `gender VARCHAR(20)`, `date_of_birth DATE`, `marital_status VARCHAR(30)`, `education_level VARCHAR(80)`, `occupation VARCHAR(100)`, `primary_phone VARCHAR(20)`, `registration_date DATE NOT NULL`, `registered_by UUID FK`, `current_kebele_id UUID NOT NULL FK`, `profile_photo VARCHAR(500)`, `id_card_photo VARCHAR(500)`, `status VARCHAR(30) NOT NULL`, `deleted_at TIMESTAMP`, `deleted_by UUID FK`, `created_at TIMESTAMP`, `updated_at TIMESTAMP` | Permanent UUID; Enum `Gender`, `MaritalStatus`, `FarmerStatus` (`ACTIVE`, `DELETED`); ManyToOne `Kebele`, `User` |
| `farmer_identifiers` | `FarmerIdentifier` (`com.farmermanagement.farmer.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `kebele_id UUID NOT NULL FK`, `sequence_number BIGINT NOT NULL`, `farmer_code VARCHAR(150) UNIQUE NOT NULL`, `status VARCHAR(30) NOT NULL`, `issued_at TIMESTAMP NOT NULL`, `ended_at TIMESTAMP`, `is_current BOOLEAN NOT NULL` | Unique `(kebele_id, sequence_number)`, Unique `farmer_code` (`FARMER-KEBELEID-ET-FARMERID`); Enum `FarmerIdentifierStatus` (`ACTIVE`, `TRANSFERRED`) |
| `farmer_contacts` | `FarmerContact` (`com.farmermanagement.farmer.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `phone_number VARCHAR(20) NOT NULL`, `contact_owner_name VARCHAR(150)`, `relationship VARCHAR(50)`, `is_primary BOOLEAN NOT NULL` | ManyToOne `Farmer` |
| `farmer_houses` | `FarmerHouse` (`com.farmermanagement.farmer.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `house_type VARCHAR(80)`, `ownership_status VARCHAR(50)`, `description TEXT`, `estimated_value NUMERIC(15,2)` | ManyToOne `Farmer` |
| `family_members` | `FamilyMember` (`com.farmermanagement.family.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `full_name VARCHAR(150) NOT NULL`, `gender VARCHAR(20)`, `date_of_birth DATE`, `relationship VARCHAR(50)`, `phone_number VARCHAR(20)`, `is_alive BOOLEAN NOT NULL`, `created_at TIMESTAMP` | ManyToOne `Farmer` |
| `family_member_events` | `FamilyMemberEvent` (`com.farmermanagement.family.entity`) | `id UUID PK`, `family_member_id UUID NOT NULL FK`, `event_type VARCHAR(50) NOT NULL`, `event_date DATE NOT NULL`, `description TEXT`, `recorded_by UUID FK` | ManyToOne `FamilyMember`, `User` |

### 4.4 Agricultural Assets & Production (`land`, `production`, `livestock`, `beekeeping`, `asset`)
| Table | Entity (Package) | Columns & PostgreSQL Types | Constraints & Relationships |
|---|---|---|---|
| `land_plots` | `LandPlot` (`com.farmermanagement.land.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `land_name VARCHAR(120)`, `area_size NUMERIC(15,2) NOT NULL`, `area_unit VARCHAR(30) NOT NULL`, `latitude NUMERIC(10,7)`, `longitude NUMERIC(10,7)`, `location_description TEXT`, `ownership_type VARCHAR(50)`, `current_status VARCHAR(50)`, `registered_at TIMESTAMP` | ManyToOne `Farmer` |
| `land_crops` | `LandCrop` (`com.farmermanagement.land.entity`) | `id UUID PK`, `land_plot_id UUID NOT NULL FK`, `crop_name VARCHAR(100) NOT NULL`, `season VARCHAR(50)`, `start_date DATE`, `end_date DATE` | ManyToOne `LandPlot` |
| `land_documents` | `LandDocument` (`com.farmermanagement.land.entity`) | `id UUID PK`, `land_plot_id UUID NOT NULL FK`, `document_type VARCHAR(80)`, `file_path VARCHAR(500) NOT NULL`, `uploaded_at TIMESTAMP` | ManyToOne `LandPlot` |
| `production_records` | `ProductionRecord` (`com.farmermanagement.production.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `land_plot_id UUID FK`, `livestock_id UUID FK`, `beehive_id UUID FK`, `product_name VARCHAR(120) NOT NULL`, `production_type VARCHAR(80)`, `quantity NUMERIC(15,2) NOT NULL`, `unit VARCHAR(30) NOT NULL`, `production_date DATE NOT NULL`, `season VARCHAR(50)`, `total_cost NUMERIC(15,2)`, `total_revenue NUMERIC(15,2)`, `profit NUMERIC(15,2)`, `recorded_by UUID FK`, `created_at TIMESTAMP` | ManyToOne `Farmer`, optional `LandPlot`, `Livestock`, `Beehive`, `User` |
| `livestock_types` | `LivestockType` (`com.farmermanagement.livestock.entity`) | `id UUID PK`, `name VARCHAR(100) UNIQUE NOT NULL`, `category VARCHAR(80)` | Unique `name` |
| `livestock` | `Livestock` (`com.farmermanagement.livestock.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `livestock_type_id UUID NOT NULL FK`, `breed VARCHAR(100)`, `purpose VARCHAR(80)`, `quantity BIGINT NOT NULL`, `condition VARCHAR(50)`, `unit_value NUMERIC(15,2)`, `total_value NUMERIC(15,2)`, `registered_at TIMESTAMP` | ManyToOne `Farmer`, `LivestockType` |
| `livestock_events` | `LivestockEvent` (`com.farmermanagement.livestock.entity`) | `id UUID PK`, `livestock_id UUID NOT NULL FK`, `event_type VARCHAR(50) NOT NULL`, `quantity BIGINT NOT NULL`, `event_date DATE NOT NULL`, `unit_value NUMERIC(15,2)`, `description TEXT`, `recorded_by UUID FK` | ManyToOne `Livestock`, `User` |
| `livestock_products` | `LivestockProduct` (`com.farmermanagement.livestock.entity`) | `id UUID PK`, `livestock_id UUID NOT NULL FK`, `product_type VARCHAR(100) NOT NULL`, `quantity NUMERIC(15,2) NOT NULL`, `unit VARCHAR(30)`, `recorded_at TIMESTAMP` | ManyToOne `Livestock` |
| `beehives` | `Beehive` (`com.farmermanagement.beekeeping.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `hive_type VARCHAR(80)`, `quantity BIGINT NOT NULL`, `condition VARCHAR(50)`, `unit_value NUMERIC(15,2)`, `total_value NUMERIC(15,2)`, `registered_at TIMESTAMP` | ManyToOne `Farmer` |
| `beehive_events` | `BeehiveEvent` (`com.farmermanagement.beekeeping.entity`) | `id UUID PK`, `beehive_id UUID NOT NULL FK`, `event_type VARCHAR(50) NOT NULL`, `quantity BIGINT NOT NULL`, `event_date DATE NOT NULL`, `description TEXT` | ManyToOne `Beehive` |
| `honey_production` | `HoneyProduction` (`com.farmermanagement.beekeeping.entity`) | `id UUID PK`, `beehive_id UUID NOT NULL FK`, `quantity NUMERIC(15,2) NOT NULL`, `unit VARCHAR(30)`, `production_date DATE NOT NULL`, `estimated_value NUMERIC(15,2)` | ManyToOne `Beehive` |
| `other_assets` | `OtherAsset` (`com.farmermanagement.asset.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `asset_name VARCHAR(120) NOT NULL`, `category VARCHAR(80)`, `description TEXT`, `quantity BIGINT`, `estimated_value NUMERIC(15,2)`, `condition VARCHAR(50)`, `registered_at TIMESTAMP` | ManyToOne `Farmer` |
| `other_asset_photos` | `OtherAssetPhoto` (`com.farmermanagement.asset.entity`) | `id UUID PK`, `other_asset_id UUID NOT NULL FK`, `photo_path VARCHAR(500) NOT NULL`, `uploaded_at TIMESTAMP` | ManyToOne `OtherAsset` |

### 4.5 Collateral, Market Prices, Transfers, Notifications, Audit & Sync
| Table | Entity (Package) | Columns & PostgreSQL Types | Constraints & Relationships |
|---|---|---|---|
| `collateral_assets` | `CollateralAsset` (`com.farmermanagement.collateral.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `asset_type VARCHAR(30) NOT NULL`, `land_plot_id UUID UNIQUE FK`, `livestock_id UUID UNIQUE FK`, `beehive_id UUID UNIQUE FK`, `other_asset_id UUID UNIQUE FK`, `estimated_value NUMERIC(15,2)`, `current_value NUMERIC(15,2)`, `status VARCHAR(20) NOT NULL`, `created_at TIMESTAMP`, `updated_at TIMESTAMP` | Enum `CollateralAssetType`, `CollateralStatus` (`FREE`, `LOCKED`); exactly one underlying asset FK populated |
| `collateral_value_history` | `CollateralValueHistory` (`com.farmermanagement.collateral.entity`) | `id UUID PK`, `collateral_asset_id UUID NOT NULL FK`, `old_value NUMERIC(15,2)`, `new_value NUMERIC(15,2) NOT NULL`, `changed_by UUID FK`, `change_date TIMESTAMP NOT NULL`, `reason TEXT` | ManyToOne `CollateralAsset`, `User` |
| `market_prices` | `MarketPrice` (`com.farmermanagement.marketprice.entity`) | `id UUID PK`, `item_name VARCHAR(120) NOT NULL`, `category VARCHAR(80)`, `unit VARCHAR(30) NOT NULL`, `price NUMERIC(15,2) NOT NULL`, `currency VARCHAR(10) NOT NULL DEFAULT 'ETB'`, `region_id UUID FK`, `woreda_id UUID FK`, `updated_by UUID FK`, `updated_at TIMESTAMP` | Cannot be deleted |
| `market_price_history` | `MarketPriceHistory` (`com.farmermanagement.marketprice.entity`) | `id UUID PK`, `market_price_id UUID NOT NULL FK`, `old_price NUMERIC(15,2)`, `new_price NUMERIC(15,2) NOT NULL`, `changed_by UUID FK`, `changed_at TIMESTAMP NOT NULL`, `reason TEXT` | ManyToOne `MarketPrice`, `User` |
| `price_suggestions` | `PriceSuggestion` (`com.farmermanagement.marketprice.entity`) | `id UUID PK`, `item_name VARCHAR(120) NOT NULL`, `category VARCHAR(80)`, `unit VARCHAR(30) NOT NULL`, `suggested_price NUMERIC(15,2) NOT NULL`, `suggested_by UUID FK`, `kebele_id UUID FK`, `status VARCHAR(30) NOT NULL`, `admin_comment TEXT`, `reviewed_by UUID FK`, `created_at TIMESTAMP`, `reviewed_at TIMESTAMP` | Enum `PriceSuggestionStatus` (`PENDING`, `APPROVED`, `REJECTED`) |
| `farmer_transfers` | `FarmerTransfer` (`com.farmermanagement.transfer.entity`) | `id UUID PK`, `farmer_id UUID NOT NULL FK`, `old_kebele_id UUID NOT NULL FK`, `new_kebele_id UUID NOT NULL FK`, `old_da_id UUID FK`, `new_da_id UUID FK`, `requested_by UUID FK`, `approved_by UUID FK`, `request_date TIMESTAMP NOT NULL`, `approval_date TIMESTAMP`, `status VARCHAR(30) NOT NULL`, `reason TEXT` | Enum `TransferStatus` (`PENDING`, `APPROVED`, `REJECTED`) |
| `notifications` | `Notification` (`com.farmermanagement.notification.entity`) | `id UUID PK`, `user_id UUID NOT NULL FK`, `title VARCHAR(150) NOT NULL`, `message TEXT NOT NULL`, `notification_type VARCHAR(50)`, `related_entity_type VARCHAR(80)`, `related_entity_id UUID`, `is_read BOOLEAN NOT NULL`, `created_at TIMESTAMP` | Protected package |
| `announcements` | `Announcement` (`com.farmermanagement.notification.entity`) | `id UUID PK`, `title VARCHAR(150) NOT NULL`, `message TEXT NOT NULL`, `created_by UUID FK`, `target_role VARCHAR(50)`, `target_kebele_id UUID FK`, `target_bank_id UUID`, `start_date TIMESTAMP`, `end_date TIMESTAMP`, `created_at TIMESTAMP` | `target_bank_id` maps to `banks.id` in combined DB |
| `announcement_reads` | `AnnouncementRead` (`com.farmermanagement.notification.entity`) | `id UUID PK`, `announcement_id UUID NOT NULL FK`, `user_id UUID NOT NULL FK`, `read_at TIMESTAMP` | Unique `(announcement_id, user_id)` |
| `audit_logs` | `AuditLog` (`com.farmermanagement.audit.entity`) | `id UUID PK`, `user_id UUID FK`, `action VARCHAR(100) NOT NULL`, `entity_name VARCHAR(100) NOT NULL`, `entity_id UUID`, `old_values JSONB`, `new_values JSONB`, `ip_address VARCHAR(60)`, `created_at TIMESTAMP` | Protected package |
| `sync_records` | `SyncRecord` (`com.farmermanagement.sync.entity`) | `id UUID PK`, `user_id UUID NOT NULL FK`, `device_id VARCHAR(150)`, `operation_type VARCHAR(50) NOT NULL`, `entity_name VARCHAR(100) NOT NULL`, `entity_id UUID`, `payload JSONB`, `status VARCHAR(30) NOT NULL`, `retry_count INTEGER NOT NULL`, `error_message TEXT`, `created_at TIMESTAMP`, `synced_at TIMESTAMP` | Enum `SyncOperationType`, `SyncStatus` |
| `backup_records` | `BackupRecord` (`com.farmermanagement.audit.entity`) | `id UUID PK`, `file_name VARCHAR(255) NOT NULL`, `file_path VARCHAR(500) NOT NULL`, `backup_type VARCHAR(50)`, `backup_size BIGINT`, `created_by UUID FK`, `status VARCHAR(30)`, `created_at TIMESTAMP` | Protected package |

### 4.6 Bank & Loan Tables (Owned by Bank/Loan Developer)
Developer 2 owns `bank/`, `loan/`, and `repayment/` for `banks`, `bank_branches`, `bank_officer_profiles`, `loan_applications`, `loans`, `loan_repayment_schedules`, `loan_collaterals`, `repayments`, and `repayment_allocations`.
- **Cross-Module Agreement Notes**:
  1. `loans` and `loan_applications` reference `com.farmermanagement.farmer.entity.Farmer`.
  2. `loan_collaterals` references `com.farmermanagement.collateral.entity.CollateralAsset` and sets `status = LOCKED` when securing an active loan, and `FREE` when released.
  3. Permanent deletion of a `Farmer` (`DELETE /api/farmers/{id}/permanent?confirm=true`) checks `LOCKED` collateral and, upon final integration with `loan/`, must also query `LoanRepository.existsByFarmerIdAndStatus(farmerId, LoanStatus.ACTIVE)`.
  4. `announcements.target_bank_id` (`UUID`) and `BackupAndDashboardService.getDashboardSummary()` loan totals integrate with `banks` and `loans` in the combined build.

## 5. API Endpoints

### 5.1 Auth, Users, Locations, Notifications & Audit (Protected)
- `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/change-password`
- `POST /api/users`, `GET /api/users`, `GET /api/users/{id}`, `PATCH /api/users/{id}/status`
- `POST/GET /api/locations/regions`, `POST/GET /api/locations/zones`, `POST/GET /api/locations/woredas`, `POST/GET /api/locations/kebeles`, `POST /api/locations/da-assignments`, `GET /api/locations/kebeles/{kebeleId}/da-assignments`
- `GET /api/notifications`, `PATCH /api/notifications/{id}/read`, `POST/GET /api/announcements`, `POST /api/announcements/{id}/read`
- `POST/GET /api/backups`, `GET /api/audit-logs`, `GET /api/dashboard/summary`

### 5.2 Farmer, Family & Agricultural Modules (Owned)
- **Farmer**:
  - `POST /api/farmers` (`SUPER_ADMIN`, `DA`)
  - `GET /api/farmers` (`SUPER_ADMIN`, `DA`)
  - `GET /api/farmers/{id}` (`SUPER_ADMIN`, `DA`, `BANK_SUPER_OFFICER`, `BANK_SUB_OFFICER`)
  - `GET /api/farmers/lookup?farmerCode=...` (`SUPER_ADMIN`, `DA`, `BANK_SUPER_OFFICER`, `BANK_SUB_OFFICER`) — masks new profile/code if identifier is `TRANSFERRED`
  - `GET /api/farmer-view/{farmerCode}` (Public read-only farmer identifier view)
  - `PUT /api/farmers/{id}` (`SUPER_ADMIN`, `DA`)
  - `DELETE /api/farmers/{id}` (soft delete; `SUPER_ADMIN`, `DA`)
  - `POST /api/farmers/{id}/restore` (`SUPER_ADMIN`)
  - `DELETE /api/farmers/{id}/permanent?confirm=true` (`SUPER_ADMIN`)
  - `POST/GET /api/farmers/{id}/contacts`, `POST/GET /api/farmers/{id}/houses`
- **Family**:
  - `POST/GET /api/farmers/{farmerId}/family-members`
  - `POST/GET /api/family-members/{memberId}/events`
- **Land**:
  - `POST/GET /api/farmers/{farmerId}/land-plots`
  - `POST/GET /api/land-plots/{plotId}/crops`, `POST/GET /api/land-plots/{plotId}/documents`
- **Production**:
  - `POST/GET /api/farmers/{farmerId}/production-records`
- **Livestock**:
  - `POST/GET /api/livestock-types`
  - `POST/GET /api/farmers/{farmerId}/livestock`
  - `POST/GET /api/livestock/{livestockId}/events`, `POST/GET /api/livestock/{livestockId}/products`
- **Beekeeping**:
  - `POST/GET /api/farmers/{farmerId}/beehives`
  - `POST/GET /api/beehives/{beehiveId}/events`, `POST/GET /api/beehives/{beehiveId}/honey-production`
- **Other Assets**:
  - `POST/GET /api/farmers/{farmerId}/other-assets`
  - `POST/GET /api/other-assets/{assetId}/photos`
- **Collateral**:
  - `POST/GET /api/farmers/{farmerId}/collaterals`
  - `PATCH /api/collaterals/{collateralId}/value`
  - `GET /api/collaterals/{collateralId}/history`
- **Market Prices**:
  - `POST /api/market-prices`, `PUT /api/market-prices/{id}`, `DELETE /api/market-prices/{id}` (blocked by rule), `GET /api/market-prices`
  - `GET /api/market-prices/{id}/history`, `DELETE /api/market-prices/history/{historyId}` (`SUPER_ADMIN`)
  - `POST/GET /api/price-suggestions`, `PATCH /api/price-suggestions/{id}/review` (`SUPER_ADMIN`)
- **Transfers**:
  - `POST /api/transfers`, `POST /api/transfers/{transferId}/approve`, `POST /api/transfers/{transferId}/reject`, `GET /api/transfers/farmer/{farmerId}`
- **Offline Sync**:
  - `POST /api/sync`, `PATCH /api/sync/{syncId}`, `GET /api/sync/pending`, `GET /api/sync`
